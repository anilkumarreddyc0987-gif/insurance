package com.insurance.application.repository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;

import com.insurance.application.dto.ClaimSearchForm;
import com.insurance.application.entity.Claim;

import jakarta.persistence.criteria.Predicate;

/** Builds the optional-filter claim search. Values are bound as parameters, never concatenated into SQL. */
public final class ClaimSpecifications {

    private ClaimSpecifications() {
    }

    public static Specification<Claim> from(ClaimSearchForm f) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (has(f.getClaimNumber())) {
                p.add(cb.like(cb.lower(root.get("claimNumber")), like(f.getClaimNumber())));
            }
            if (has(f.getCustomerNumber())) {
                p.add(cb.like(cb.lower(root.get("customer").get("customerNumber")), like(f.getCustomerNumber())));
            }
            if (has(f.getPolicyNumber())) {
                p.add(cb.like(cb.lower(root.get("policy").get("policyNumber")), like(f.getPolicyNumber())));
            }
            if (has(f.getRegistration())) {
                String compact = f.getRegistration().replace(" ", "").toLowerCase(Locale.ROOT);
                p.add(cb.like(cb.function("replace", String.class,
                        cb.lower(root.get("vehicle").get("registrationNumber")), cb.literal(" "), cb.literal("")),
                        "%" + escape(compact) + "%"));
            }
            if (f.getStatus() != null) {
                p.add(cb.equal(root.get("status"), f.getStatus()));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
    }

    public static Specification<Claim> createdBetween(LocalDateTime from, LocalDateTime to) {
        return (root, query, cb) -> cb.and(cb.greaterThanOrEqualTo(root.get("createdAt"), from),
                cb.lessThan(root.get("createdAt"), to));
    }

    private static boolean has(String s) {
        return s != null && !s.isBlank();
    }

    static String like(String term) {
        return "%" + escape(term.trim().toLowerCase(Locale.ROOT)) + "%";
    }

    static String escape(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
