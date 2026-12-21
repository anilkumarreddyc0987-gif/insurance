package com.insurance.application.service.impl;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.insurance.application.dto.CustomerForm;
import com.insurance.application.dto.CustomerSearchForm;
import com.insurance.application.dto.VehicleForm;
import com.insurance.application.dto.Views.CustomerDetail;
import com.insurance.application.dto.Views.CustomerSummary;
import com.insurance.application.entity.Customer;
import com.insurance.application.entity.Vehicle;
import com.insurance.application.exception.BusinessRuleException;
import com.insurance.application.service.AuditService;
import com.insurance.application.exception.ResourceNotFoundException;
import com.insurance.application.repository.ClaimRepository;
import com.insurance.application.repository.CustomerRepository;
import com.insurance.application.repository.InteractionRepository;
import com.insurance.application.repository.PolicyRepository;
import com.insurance.application.repository.VehicleRepository;
import com.insurance.application.service.CustomerService;

@Service
public class CustomerServiceImpl implements CustomerService {

    private static final Pageable LIMIT = PageRequest.of(0, 25);

    private final CustomerRepository customers;
    private final PolicyRepository policies;
    private final VehicleRepository vehicles;
    private final ClaimRepository claims;
    private final InteractionRepository interactions;
    private final AuditService audit;
    private final com.insurance.application.service.PolicyService policyService;
    private final com.insurance.application.repository.InsuranceProductRepository products;

    public CustomerServiceImpl(CustomerRepository customers, PolicyRepository policies, VehicleRepository vehicles,
                               ClaimRepository claims, InteractionRepository interactions,
                               AuditService audit, com.insurance.application.service.PolicyService policyService,
                               com.insurance.application.repository.InsuranceProductRepository products) {
        this.policyService = policyService;
        this.products = products;
        this.customers = customers;
        this.policies = policies;
        this.vehicles = vehicles;
        this.claims = claims;
        this.interactions = interactions;
        this.audit = audit;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CustomerSummary> search(CustomerSearchForm form) {
        String term = form.getTerm() == null ? "" : form.getTerm().trim();
        if (term.isEmpty()) {
            return List.of();
        }
        String field = form.getField() == null || form.getField().isBlank() ? "ANY" : form.getField().toUpperCase(Locale.ROOT);
        String compact = term.replace(" ", "");

        Map<Long, Customer> found = new LinkedHashMap<>();
        if (matches(field, "CUSTOMER_ID")) {
            customers.findByCustomerNumberIgnoreCase(term).ifPresent(c -> found.put(c.getId(), c));
            if (term.chars().allMatch(Character::isDigit)) {
                customers.findByCustomerNumberIgnoreCase("CUST-" + term).ifPresent(c -> found.put(c.getId(), c));
            }
        }
        if (matches(field, "NAME")) {
            customers.searchByName(term, LIMIT).forEach(c -> found.put(c.getId(), c));
        }
        if (matches(field, "POLICY")) {
            customers.searchByPolicyNumber(term, LIMIT).forEach(c -> found.put(c.getId(), c));
        }
        if (matches(field, "MOBILE")) {
            customers.searchByMobile(compact, LIMIT).forEach(c -> found.put(c.getId(), c));
        }
        if (matches(field, "EMAIL")) {
            customers.findByEmailContainingIgnoreCaseOrderByLastName(term, LIMIT).forEach(c -> found.put(c.getId(), c));
        }
        if (matches(field, "VEHICLE")) {
            customers.searchByRegistration(compact.toLowerCase(Locale.ROOT), LIMIT).forEach(c -> found.put(c.getId(), c));
        }
        return found.values().stream().map(Mappers::summary).limit(25).toList();
    }

    private static boolean matches(String selected, String candidate) {
        return "ANY".equals(selected) || candidate.equals(selected);
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerDetail getDetail(Long id) {
        Customer c = customers.findById(id).orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
        return new CustomerDetail(c.getId(), c.getCustomerNumber(), Mappers.fullName(c), c.getMobile(), c.getEmail(),
                c.getAddressLine() + ", " + c.getCity() + ", " + c.getPostalCode(),
                policies.findByCustomerIdOrderByExpiryDateDesc(id).stream().map(Mappers::policy).toList(),
                vehicles.findByCustomerIdOrderByRegistrationNumber(id).stream().map(Mappers::vehicle).toList(),
                claims.findByCustomerIdOrderByCreatedAtDesc(id).size(),
                interactions.findByCustomerIdOrderByCreatedAtDesc(id).size());
    }

    @Override
    @Transactional
    public Long create(CustomerForm form) {
        return create(form, null);
    }

    @Override
    @Transactional
    public Long create(CustomerForm form, String customerNumber) {
        if (customerNumber != null && customers.findByCustomerNumberIgnoreCase(customerNumber).isPresent()) {
            throw new BusinessRuleException("Customer number " + customerNumber + " already exists.");
        }
        if (customers.existsByEmailIgnoreCase(form.getEmail().trim())) {
            throw new BusinessRuleException("A customer with this email address already exists. Search the workspace first.");
        }
        List<com.insurance.application.entity.InsuranceProduct> chosenProducts = new java.util.ArrayList<>();
        for (Long productId : new java.util.LinkedHashSet<>(form.getProductIds())) {
            chosenProducts.add(products.findById(productId).filter(com.insurance.application.entity.InsuranceProduct::isActive)
                    .orElseThrow(() -> new BusinessRuleException("A selected insurance product is not available.")));
        }
        boolean needsVehicle = chosenProducts.stream().anyMatch(p -> p.getCategory().isRequiresVehicle());
        boolean hasVehicle = form.getVehicleRegistration() != null && !form.getVehicleRegistration().isBlank();
        if (needsVehicle && (!hasVehicle || isBlank(form.getVehicleMake()) || isBlank(form.getVehicleModel())
                || form.getVehicleYear() == null)) {
            throw new BusinessRuleException("A vehicle insurance is selected: enter the vehicle registration, make, model and year.");
        }
        Customer c = Customer.create();
        c.setCustomerNumber(customerNumber != null ? customerNumber : "TMP-" + java.util.UUID.randomUUID().toString().substring(0, 12));
        apply(c, form);
        customers.save(c);
        if (customerNumber == null) {
            c.setCustomerNumber(String.format("CUST-%d", 1000 + c.getId()));
        }
        audit.log("CUSTOMER_CREATED", "Customer", c.getId(), c.getCustomerNumber());

        List<Long> vehicleIds = new java.util.ArrayList<>();
        if (hasVehicle) {
            VehicleForm vf = new VehicleForm();
            vf.setRegistrationNumber(form.getVehicleRegistration());
            vf.setMake(form.getVehicleMake());
            vf.setModel(form.getVehicleModel());
            vf.setManufactureYear(form.getVehicleYear());
            vf.setColour(form.getVehicleColour());
            vehicleIds.add(addVehicle(c.getId(), vf));
        }
        for (com.insurance.application.entity.InsuranceProduct product : chosenProducts) {
            policyService.issue(c.getId(), product.getId(), vehicleIds, form.getPolicyStartDate(), form.getPaymentStatus());
        }
        return c.getId();
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerForm getForm(Long id) {
        Customer c = customers.findById(id).orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
        CustomerForm f = new CustomerForm();
        f.setFirstName(c.getFirstName());
        f.setLastName(c.getLastName());
        f.setMobile(c.getMobile());
        f.setEmail(c.getEmail());
        f.setAddressLine(c.getAddressLine());
        f.setCity(c.getCity());
        f.setPostalCode(c.getPostalCode());
        return f;
    }

    @Override
    @Transactional
    public void update(Long id, CustomerForm form) {
        Customer c = customers.findById(id).orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
        if (customers.existsByEmailIgnoreCaseAndIdNot(form.getEmail().trim(), id)) {
            throw new BusinessRuleException("Another customer already uses this email address.");
        }
        apply(c, form);
        audit.log("CUSTOMER_UPDATED", "Customer", c.getId(), c.getCustomerNumber());
    }

    @Override
    @Transactional
    public Long addVehicle(Long customerId, VehicleForm form) {
        Customer c = customers.findById(customerId).orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
        String reg = form.getRegistrationNumber().trim().toUpperCase(Locale.ROOT).replaceAll("\\s+", " ");
        if (vehicles.existsByRegistrationNumberIgnoreCase(reg)) {
            throw new BusinessRuleException("A vehicle with this registration is already on the system.");
        }
        Vehicle v = Vehicle.create();
        v.setCustomer(c);
        v.setRegistrationNumber(reg);
        v.setMake(form.getMake().trim());
        v.setModel(form.getModel().trim());
        v.setManufactureYear(form.getManufactureYear());
        v.setColour(form.getColour() == null || form.getColour().isBlank() ? null : form.getColour().trim());
        vehicles.save(v);
        audit.log("VEHICLE_ADDED", "Customer", c.getId(), "vehicle " + v.getId());
        return v.getId();
    }

    private static void apply(Customer c, CustomerForm f) {
        c.setFirstName(f.getFirstName().trim());
        c.setLastName(f.getLastName().trim());
        c.setMobile(f.getMobile().trim());
        c.setEmail(f.getEmail().trim());
        c.setAddressLine(f.getAddressLine().trim());
        c.setCity(f.getCity().trim());
        c.setPostalCode(f.getPostalCode().trim().toUpperCase(Locale.ROOT));
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
