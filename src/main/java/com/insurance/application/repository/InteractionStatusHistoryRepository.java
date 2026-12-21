package com.insurance.application.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.insurance.application.entity.InteractionStatusHistory;

public interface InteractionStatusHistoryRepository extends JpaRepository<InteractionStatusHistory, Long> {
}
