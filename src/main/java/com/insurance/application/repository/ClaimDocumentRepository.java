package com.insurance.application.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.insurance.application.entity.ClaimDocument;

public interface ClaimDocumentRepository extends JpaRepository<ClaimDocument, Long> {
}
