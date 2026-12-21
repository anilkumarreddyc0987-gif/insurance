package com.insurance.application.repository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;

import com.insurance.application.dto.InteractionSearchForm;
import com.insurance.application.entity.Interaction;
import com.insurance.application.enums.InteractionStatus;

import jakarta.persistence.criteria.Predicate;

public final class InteractionSpecifications {

    private InteractionSpecifications() {
    }

    public static Specification<Interaction> from(InteractionSearchForm f) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (f.getKeyword() != null && !f.getKeyword().isBlank()) {
                String like = ClaimSpecifications.like(f.getKeyword());
                p.add(cb.or(cb.like(cb.lower(root.get("subject")), like),
                        cb.like(cb.lower(root.get("referenceNumber")), like)));
            }
            if (f.getCustomerNumber() != null && !f.getCustomerNumber().isBlank()) {
                p.add(cb.like(cb.lower(root.get("customer").get("customerNumber")), ClaimSpecifications.like(f.getCustomerNumber())));
            }
            if (f.getStatus() != null) {
                p.add(cb.equal(root.get("status"), f.getStatus()));
            }
            if (f.getCategory() != null) {
                p.add(cb.equal(root.get("category"), f.getCategory()));
            }
            if (f.getAssigneeId() != null) {
                p.add(cb.equal(root.get("assignedTo").get("id"), f.getAssigneeId()));
            }
            if (f.isPendingFollowUps()) {
                p.add(cb.isNotNull(root.get("followUpDate")));
                p.add(cb.not(root.get("status").in(InteractionStatus.RESOLVED, InteractionStatus.CLOSED)));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
    }
}
