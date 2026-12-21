package com.insurance.application.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.insurance.application.entity.Customer;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    Optional<Customer> findByCustomerNumberIgnoreCase(String customerNumber);

    @Query("""
            select c from Customer c
            where lower(concat(c.firstName, ' ', c.lastName)) like lower(concat('%', :term, '%'))
            order by c.lastName, c.firstName""")
    List<Customer> searchByName(@Param("term") String term, Pageable pageable);

    @Query("""
            select c from Customer c
            where replace(c.mobile, ' ', '') like concat('%', :term, '%')
            order by c.lastName, c.firstName""")
    List<Customer> searchByMobile(@Param("term") String term, Pageable pageable);

    List<Customer> findByEmailContainingIgnoreCaseOrderByLastName(String email, Pageable pageable);

    @Query("select distinct p.customer from Policy p where lower(p.policyNumber) like lower(concat('%', :term, '%'))")
    List<Customer> searchByPolicyNumber(@Param("term") String term, Pageable pageable);

    @Query("""
            select distinct v.customer from Vehicle v
            where replace(lower(v.registrationNumber), ' ', '') like concat('%', :term, '%')""")
    List<Customer> searchByRegistration(@Param("term") String term, Pageable pageable);
}
