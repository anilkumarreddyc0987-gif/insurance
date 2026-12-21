package com.insurance.application.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.insurance.application.entity.Claim;
import com.insurance.application.enums.ClaimStatus;

public interface ClaimRepository extends JpaRepository<Claim, Long>, JpaSpecificationExecutor<Claim> {

    long countByStatus(ClaimStatus status);

    /** Same vehicle and incident date already claimed (cancelled and rejected claims do not count). */
    boolean existsByVehicleIdAndIncidentDateAndStatusNotIn(Long vehicleId, LocalDate incidentDate,
                                                           Collection<ClaimStatus> ignored);

    /** Money already committed on a policy by other approved or settled claims. */
    @Query("""
            select coalesce(sum(c.approvedAmount), 0) from Claim c
            where c.policy.id = :policyId and c.id <> :excludeClaimId
              and c.status in (com.insurance.application.enums.ClaimStatus.APPROVED,
                               com.insurance.application.enums.ClaimStatus.SETTLED)""")
    BigDecimal sumCommittedByPolicy(@Param("policyId") Long policyId, @Param("excludeClaimId") Long excludeClaimId);

    /** The signed-in agent's own work queue, oldest first. */
    List<Claim> findTop5ByAssignedToUsernameAndStatusInOrderByCreatedAtAsc(String username, Collection<ClaimStatus> statuses);

    List<Claim> findTop5ByOrderByCreatedAtDescIdDesc();

    List<Claim> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    /** Claims on a policy that are still being worked on (used by the eligibility rules). */
    @Query("""
            select count(c) from Claim c
            where c.policy.id = :policyId
              and c.status in (com.insurance.application.enums.ClaimStatus.SUBMITTED,
                               com.insurance.application.enums.ClaimStatus.UNDER_REVIEW,
                               com.insurance.application.enums.ClaimStatus.ADDITIONAL_INFORMATION_REQUIRED)""")
    long countOpenByPolicy(@Param("policyId") Long policyId);

    @Query("select c.status, count(c), coalesce(sum(c.requestedAmount), 0), coalesce(sum(c.approvedAmount), 0) "
            + "from Claim c where c.createdAt >= :from and c.createdAt < :to group by c.status")
    List<Object[]> summaryByStatus(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
