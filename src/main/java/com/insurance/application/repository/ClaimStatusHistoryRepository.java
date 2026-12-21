package com.insurance.application.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.insurance.application.entity.ClaimStatusHistory;

public interface ClaimStatusHistoryRepository extends JpaRepository<ClaimStatusHistory, Long> {
}
