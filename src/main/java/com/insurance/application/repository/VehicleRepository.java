package com.insurance.application.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.insurance.application.entity.Vehicle;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    boolean existsByRegistrationNumberIgnoreCase(String registrationNumber);

    java.util.Optional<Vehicle> findByRegistrationNumberIgnoreCase(String registrationNumber);

    List<Vehicle> findByCustomerIdOrderByRegistrationNumber(Long customerId);
}
