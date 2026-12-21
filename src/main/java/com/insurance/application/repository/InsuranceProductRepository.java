package com.insurance.application.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.insurance.application.entity.InsuranceProduct;

public interface InsuranceProductRepository extends JpaRepository<InsuranceProduct, Long> {

    List<InsuranceProduct> findByActiveTrueOrderByName();

    List<InsuranceProduct> findAllByOrderByName();

    Optional<InsuranceProduct> findByCodeIgnoreCase(String code);
}
