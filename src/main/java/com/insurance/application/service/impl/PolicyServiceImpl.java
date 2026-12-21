package com.insurance.application.service.impl;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.insurance.application.dto.PolicyForm;
import com.insurance.application.entity.Customer;
import com.insurance.application.entity.Policy;
import com.insurance.application.entity.Vehicle;
import com.insurance.application.enums.PolicyStatus;
import com.insurance.application.enums.ServiceType;
import com.insurance.application.exception.BusinessRuleException;
import com.insurance.application.exception.ResourceNotFoundException;
import com.insurance.application.repository.CustomerRepository;
import com.insurance.application.repository.PolicyRepository;
import com.insurance.application.repository.VehicleRepository;
import com.insurance.application.service.AuditService;
import com.insurance.application.service.PolicyService;

@Service
public class PolicyServiceImpl implements PolicyService {

    private final CustomerRepository customers;
    private final PolicyRepository policies;
    private final VehicleRepository vehicles;
    private final AuditService audit;
    private final com.insurance.application.repository.InsuranceProductRepository products;

    public PolicyServiceImpl(CustomerRepository customers, PolicyRepository policies, VehicleRepository vehicles,
                             AuditService audit, com.insurance.application.repository.InsuranceProductRepository products) {
        this.products = products;
        this.customers = customers;
        this.policies = policies;
        this.vehicles = vehicles;
        this.audit = audit;
    }

    /** Business rules shared by the manual form and the bulk import (which validates before it saves). */
    public static void checkRules(PolicyForm form) {
        if (!form.getExpiryDate().isAfter(form.getStartDate())) {
            throw new BusinessRuleException("The expiry date must be after the start date.");
        }
        if (form.getExpiryDate().isAfter(form.getStartDate().plusYears(2))) {
            throw new BusinessRuleException("A policy cannot run for more than two years.");
        }
        Set<ServiceType> cover = new HashSet<>(form.getCoverageTypes());
        Set<ServiceType> excluded = new HashSet<>(form.getExclusions() == null ? Set.of() : form.getExclusions());
        if (cover.stream().anyMatch(excluded::contains)) {
            throw new BusinessRuleException("A type of cover cannot be both included and excluded.");
        }
    }

    @Override
    @Transactional
    public Long create(Long customerId, PolicyForm form) {
        return create(customerId, form, null);
    }

    @Override
    @Transactional
    public Long create(Long customerId, PolicyForm form, String policyNumber) {
        Customer customer = customers.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
        checkRules(form);
        Set<ServiceType> cover = new HashSet<>(form.getCoverageTypes());
        Set<ServiceType> excluded = new HashSet<>(form.getExclusions() == null ? Set.of() : form.getExclusions());
        if (policyNumber != null && policies.findByPolicyNumberIgnoreCase(policyNumber).isPresent()) {
            throw new BusinessRuleException("Policy number " + policyNumber + " already exists.");
        }
        Set<Vehicle> chosen = new HashSet<>(vehicles.findAllById(form.getVehicleIds()));
        if (chosen.size() != new HashSet<>(form.getVehicleIds()).size()
                || chosen.stream().anyMatch(v -> !v.getCustomer().getId().equals(customer.getId()))) {
            throw new BusinessRuleException("Every selected vehicle must belong to this customer.");
        }

        Policy policy = Policy.create();
        policy.setPolicyNumber(policyNumber != null ? policyNumber : "TMP-" + java.util.UUID.randomUUID().toString().substring(0, 12));
        policy.setCustomer(customer);
        policy.setStatus(form.getStatus());
        policy.setStartDate(form.getStartDate());
        policy.setExpiryDate(form.getExpiryDate());
        policy.setPremiumAmount(form.getPremiumAmount());
        policy.setPaymentStatus(form.getPaymentStatus());
        policy.setCoverageTypes(join(cover));
        policy.setExclusions(excluded.isEmpty() ? null : join(excluded));
        policy.setDeductible(form.getDeductible());
        policy.setCoverageLimit(form.getCoverageLimit());
        policy.setVehicles(chosen);
        policies.save(policy);
        if (policyNumber == null) {
            policy.setPolicyNumber(String.format("POL-%d", 2000 + policy.getId()));
        }
        audit.log("POLICY_CREATED", "Policy", policy.getId(), policy.getPolicyNumber());
        return policy.getId();
    }

    @Override
    @Transactional
    public Long issue(Long customerId, Long productId, java.util.List<Long> vehicleIds, java.time.LocalDate startDate,
                      com.insurance.application.enums.PaymentStatus paymentStatus) {
        Customer customer = customers.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
        com.insurance.application.entity.InsuranceProduct product = products.findById(productId)
                .filter(com.insurance.application.entity.InsuranceProduct::isActive)
                .orElseThrow(() -> new BusinessRuleException("That insurance product is not available."));
        Set<Vehicle> chosen = new HashSet<>();
        if (product.getCategory().isRequiresVehicle()) {
            if (vehicleIds == null || vehicleIds.isEmpty()) {
                throw new BusinessRuleException(product.getName() + " is a vehicle insurance: select at least one vehicle.");
            }
            chosen.addAll(vehicles.findAllById(vehicleIds));
            if (chosen.size() != new HashSet<>(vehicleIds).size()
                    || chosen.stream().anyMatch(v -> !v.getCustomer().getId().equals(customer.getId()))) {
                throw new BusinessRuleException("Every selected vehicle must belong to this customer.");
            }
        }
        LocalDate start = startDate == null ? LocalDate.now() : startDate;
        Set<Long> chosenIds = chosen.stream().map(Vehicle::getId).collect(Collectors.toSet());
        boolean duplicate = policies.findByCustomerIdOrderByExpiryDateDesc(customerId).stream()
                .anyMatch(p -> p.getStatus() == PolicyStatus.ACTIVE && product.getName().equals(p.getProductName())
                        && !p.getExpiryDate().isBefore(start)
                        && p.getVehicles().stream().map(Vehicle::getId).collect(Collectors.toSet()).equals(chosenIds));
        if (duplicate) {
            throw new BusinessRuleException("The customer already has an active " + product.getName()
                    + " policy" + (chosen.isEmpty() ? "" : " for the selected vehicle(s)") + ".");
        }

        Policy policy = Policy.create();
        policy.setPolicyNumber("TMP-" + java.util.UUID.randomUUID().toString().substring(0, 12));
        policy.setCustomer(customer);
        policy.setCategory(product.getCategory());
        policy.setProductName(product.getName());
        policy.setStatus(PolicyStatus.ACTIVE);
        policy.setStartDate(start);
        policy.setExpiryDate(start.plusMonths(product.getTermMonths()));
        policy.setPremiumAmount(product.getBasePremium());
        policy.setPaymentStatus(paymentStatus == null ? com.insurance.application.enums.PaymentStatus.PAID : paymentStatus);
        policy.setCoverageTypes(product.getCoverageTypes());
        policy.setExclusions(product.getExclusions());
        policy.setDeductible(product.getDeductible());
        policy.setCoverageLimit(product.getCoverageLimit());
        policy.setVehicles(chosen);
        policies.save(policy);
        policy.setPolicyNumber(String.format("POL-%d", 2000 + policy.getId()));
        audit.log("POLICY_ISSUED", "Policy", policy.getId(), product.getCode());
        return policy.getId();
    }

    @Override
    @Transactional
    public void update(Long policyId, PolicyForm form) {
        Policy policy = policies.findById(policyId).orElseThrow(() -> new ResourceNotFoundException("Policy not found"));
        checkRules(form);
        Set<Vehicle> chosen = new HashSet<>(vehicles.findAllById(form.getVehicleIds()));
        if (chosen.size() != new HashSet<>(form.getVehicleIds()).size()
                || chosen.stream().anyMatch(v -> !v.getCustomer().getId().equals(policy.getCustomer().getId()))) {
            throw new BusinessRuleException("Every selected vehicle must belong to this customer.");
        }
        Set<ServiceType> excluded = new HashSet<>(form.getExclusions() == null ? Set.of() : form.getExclusions());
        policy.setStatus(form.getStatus());
        policy.setStartDate(form.getStartDate());
        policy.setExpiryDate(form.getExpiryDate());
        policy.setPremiumAmount(form.getPremiumAmount());
        policy.setPaymentStatus(form.getPaymentStatus());
        policy.setCoverageTypes(join(new HashSet<>(form.getCoverageTypes())));
        policy.setExclusions(excluded.isEmpty() ? null : join(excluded));
        policy.setDeductible(form.getDeductible());
        policy.setCoverageLimit(form.getCoverageLimit());
        policy.setVehicles(chosen);
        audit.log("POLICY_UPDATED", "Policy", policy.getId(), policy.getPolicyNumber());
    }

    private static String join(Set<ServiceType> types) {
        return types.stream().sorted().map(Enum::name).collect(Collectors.joining(","));
    }
}
