package com.insurance.application.service.impl;

import java.util.Arrays;
import java.util.List;

import com.insurance.application.dto.Views.*;
import com.insurance.application.entity.*;

/** Entity-to-DTO mapping. Call only inside a transaction (lazy associations are touched here). */
final class Mappers {

    private Mappers() {
    }

    static String fullName(Customer c) {
        return c.getFirstName() + " " + c.getLastName();
    }

    static CustomerSummary summary(Customer c) {
        return new CustomerSummary(c.getId(), c.getCustomerNumber(), fullName(c), c.getMobile(), c.getEmail(), c.getCity());
    }

    static VehicleView vehicle(Vehicle v) {
        return new VehicleView(v.getId(), v.getRegistrationNumber(), v.getMake() + " " + v.getModel(),
                v.getManufactureYear(), v.getColour());
    }

    static List<String> split(String csv) {
        if (csv == null || csv.isBlank()) {
            return List.of();
        }
        return Arrays.stream(csv.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    /** Parses a comma separated list of cover codes; unknown codes are skipped rather than failing a check. */
    static java.util.Set<com.insurance.application.enums.ServiceType> services(String csv) {
        java.util.Set<com.insurance.application.enums.ServiceType> result =
                java.util.EnumSet.noneOf(com.insurance.application.enums.ServiceType.class);
        for (String token : split(csv)) {
            try {
                result.add(com.insurance.application.enums.ServiceType.valueOf(token));
            } catch (IllegalArgumentException ignored) {
                // skipped
            }
        }
        return result;
    }

    static PolicyView policy(Policy p) {
        return new PolicyView(p.getId(), p.getPolicyNumber(), p.getStatus(), p.getStartDate(), p.getExpiryDate(),
                p.getPaymentStatus(), p.getPremiumAmount(), split(p.getCoverageTypes()), split(p.getExclusions()),
                p.getDeductible(), p.getCoverageLimit(), p.getVehicles().stream().map(Mappers::vehicle).toList(),
                p.getProductName(), p.getCategory());
    }

    static ProductView product(InsuranceProduct p) {
        return new ProductView(p.getId(), p.getCode(), p.getCategory(), p.getName(), p.getDescription(), split(p.getCoverageTypes()),
                split(p.getExclusions()), p.getDeductible(), p.getCoverageLimit(), p.getBasePremium(),
                p.getTermMonths(), p.isActive());
    }

    static ClaimSummary claim(Claim c) {
        return new ClaimSummary(c.getId(), c.getClaimNumber(), fullName(c.getCustomer()), c.getPolicy().getPolicyNumber(),
                c.getVehicle().getRegistrationNumber(), c.getIncidentDate(), c.getRequestedAmount(),
                c.getApprovedAmount(), c.getStatus(), c.getAssignedTo() == null ? null : c.getAssignedTo().getFullName(),
                c.getCreatedAt());
    }

    static InteractionSummary interaction(Interaction i) {
        return new InteractionSummary(i.getId(), i.getReferenceNumber(), fullName(i.getCustomer()),
                i.getCustomer().getCustomerNumber(), i.getChannel(), i.getCategory(), i.getStatus(), i.getSubject(),
                i.getAssignedTo() == null ? null : i.getAssignedTo().getFullName(), i.getFollowUpDate(), i.getCreatedAt());
    }

    static ProviderView provider(Provider p) {
        return new ProviderView(p.getId(), p.getName(), p.getCategory(), p.getAddressLine(), p.getCity(),
                p.getPostalCode(), p.getPhone(), p.getEmail(), p.getWorkingHours(), p.isInNetwork(), p.isActive());
    }
}
