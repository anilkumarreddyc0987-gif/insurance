package com.insurance.application.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.insurance.application.entity.Policy;
import com.insurance.application.enums.PolicyStatus;

public interface PolicyRepository extends JpaRepository<Policy, Long> {

    long countByStatus(PolicyStatus status);

    long countByStatusAndExpiryDateBetween(PolicyStatus status, LocalDate from, LocalDate to);

    List<Policy> findByCustomerIdOrderByExpiryDateDesc(Long customerId);

    Optional<Policy> findByPolicyNumberIgnoreCase(String policyNumber);

    /** Used to spot a duplicate policy when a file row has no policy number. */
    List<Policy> findByCustomerIdAndStartDateAndExpiryDate(Long customerId, LocalDate startDate, LocalDate expiryDate);
}
