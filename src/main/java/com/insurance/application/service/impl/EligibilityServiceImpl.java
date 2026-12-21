package com.insurance.application.service.impl;

import java.time.LocalDate;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.insurance.application.dto.EligibilityForm;
import com.insurance.application.dto.Views.EligibilityOutcome;
import com.insurance.application.entity.Policy;
import com.insurance.application.entity.Vehicle;
import com.insurance.application.enums.EligibilityResult;
import com.insurance.application.exception.BusinessRuleException;
import com.insurance.application.exception.ResourceNotFoundException;
import com.insurance.application.repository.ClaimRepository;
import com.insurance.application.repository.PolicyRepository;
import com.insurance.application.repository.VehicleRepository;
import com.insurance.application.service.AuditService;
import com.insurance.application.service.EligibilityService;

@Service
public class EligibilityServiceImpl implements EligibilityService {

    private final PolicyRepository policies;
    private final VehicleRepository vehicles;
    private final ClaimRepository claims;
    private final EligibilityEngine engine;
    private final AuditService audit;

    public EligibilityServiceImpl(PolicyRepository policies, VehicleRepository vehicles, ClaimRepository claims,
                                  EligibilityEngine engine, AuditService audit) {
        this.policies = policies;
        this.vehicles = vehicles;
        this.claims = claims;
        this.engine = engine;
        this.audit = audit;
    }

    @Override
    @Transactional
    public EligibilityOutcome check(EligibilityForm form) {
        Policy policy = policies.findById(form.getPolicyId())
                .orElseThrow(() -> new ResourceNotFoundException("Policy not found"));
        if (policy.getCategory() != com.insurance.application.enums.InsuranceCategory.VEHICLE) {
            throw new BusinessRuleException("Claims and eligibility checks currently support vehicle insurance only.");
        }
        if (!policy.getCustomer().getId().equals(form.getCustomerId())) {
            throw new BusinessRuleException("The policy does not belong to the selected customer.");
        }
        Vehicle vehicle = vehicles.findById(form.getVehicleId())
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found"));

        EligibilityEngine.Input input = new EligibilityEngine.Input(
                policy.getStatus(), policy.getStartDate(), policy.getExpiryDate(), policy.getPaymentStatus(),
                Mappers.services(policy.getCoverageTypes()), Mappers.services(policy.getExclusions()), policy.getDeductible(),
                claims.countOpenByPolicy(policy.getId()),
                policy.getVehicles().stream().anyMatch(v -> v.getId().equals(vehicle.getId())),
                form.getServiceType(), LocalDate.now());

        EligibilityEngine.Evaluation evaluation = engine.evaluate(input);
        audit.log("ELIGIBILITY_CHECK", "Policy", policy.getId(),
                form.getServiceType() + " -> " + evaluation.result());

        return new EligibilityOutcome(evaluation.result(), policy.getPolicyNumber(),
                vehicle.getRegistrationNumber() + " (" + vehicle.getMake() + " " + vehicle.getModel() + ")",
                form.getServiceType(), summaryText(evaluation.result()), evaluation.checks());
    }

    private static String summaryText(EligibilityResult result) {
        return switch (result) {
            case ELIGIBLE -> "All demonstration rules passed.";
            case PENDING_REVIEW -> "No rule failed, but at least one needs a review before proceeding.";
            case NOT_ELIGIBLE -> "At least one demonstration rule failed.";
        };
    }

}
