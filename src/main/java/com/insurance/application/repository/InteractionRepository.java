package com.insurance.application.repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.insurance.application.entity.Interaction;
import com.insurance.application.enums.InteractionStatus;

public interface InteractionRepository extends JpaRepository<Interaction, Long>, JpaSpecificationExecutor<Interaction> {

    long countByStatus(InteractionStatus status);

    long countByFollowUpDateIsNotNullAndStatusNotIn(Collection<InteractionStatus> statuses);

    List<Interaction> findTop5ByOrderByCreatedAtDescIdDesc();

    List<Interaction> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    List<Interaction> findTop5ByAssignedToUsernameAndFollowUpDateLessThanEqualAndStatusNotInOrderByFollowUpDateAsc(
            String username, LocalDate date, Collection<InteractionStatus> statuses);

    long countByFollowUpDateLessThanEqualAndStatusNotIn(LocalDate date, Collection<InteractionStatus> statuses);

    @Query("select i.category, i.status, count(i) from Interaction i "
            + "where i.createdAt >= :from and i.createdAt < :to group by i.category, i.status")
    List<Object[]> summaryByCategoryAndStatus(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
