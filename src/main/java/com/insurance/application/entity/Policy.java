package com.insurance.application.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import com.insurance.application.enums.*;
import jakarta.persistence.*;

@Entity
@Table(name = "policies")
public class Policy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "policy_number", nullable = false, unique = true, length = 30)
    private String policyNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id")
    private Customer customer;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 40)
    private PolicyStatus status;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "expiry_date", nullable = false)
    private LocalDate expiryDate;

    @Column(name = "premium_amount", nullable = false)
    private BigDecimal premiumAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 40)
    private PaymentStatus paymentStatus;

    @Column(name = "coverage_types", nullable = false, length = 200)
    private String coverageTypes;

    @Column(name = "exclusions", length = 200)
    private String exclusions;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 20)
    private InsuranceCategory category = InsuranceCategory.VEHICLE;

    @Column(name = "product_name", length = 100)
    private String productName;

    @Column(name = "deductible", nullable = false)
    private BigDecimal deductible;

    @Column(name = "coverage_limit", nullable = false)
    private BigDecimal coverageLimit;

    @ManyToMany
    @JoinTable(name = "policy_vehicles", joinColumns = @JoinColumn(name = "policy_id"),
            inverseJoinColumns = @JoinColumn(name = "vehicle_id"))
    private Set<Vehicle> vehicles = new HashSet<>();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected Policy() {
        // required by JPA
    }

    public Long getId() { return id; }

    public String getPolicyNumber() { return policyNumber; }

    public void setPolicyNumber(String policyNumber) { this.policyNumber = policyNumber; }

    public Customer getCustomer() { return customer; }

    public void setCustomer(Customer customer) { this.customer = customer; }

    public InsuranceCategory getCategory() { return category; }

    public void setCategory(InsuranceCategory category) { this.category = category; }

    public String getProductName() { return productName; }

    public void setProductName(String productName) { this.productName = productName; }

    public PolicyStatus getStatus() { return status; }

    public void setStatus(PolicyStatus status) { this.status = status; }

    public LocalDate getStartDate() { return startDate; }

    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public LocalDate getExpiryDate() { return expiryDate; }

    public void setExpiryDate(LocalDate expiryDate) { this.expiryDate = expiryDate; }

    public BigDecimal getPremiumAmount() { return premiumAmount; }

    public void setPremiumAmount(BigDecimal premiumAmount) { this.premiumAmount = premiumAmount; }

    public PaymentStatus getPaymentStatus() { return paymentStatus; }

    public void setPaymentStatus(PaymentStatus paymentStatus) { this.paymentStatus = paymentStatus; }

    public String getCoverageTypes() { return coverageTypes; }

    public void setCoverageTypes(String coverageTypes) { this.coverageTypes = coverageTypes; }

    public String getExclusions() { return exclusions; }

    public void setExclusions(String exclusions) { this.exclusions = exclusions; }

    public BigDecimal getDeductible() { return deductible; }

    public void setDeductible(BigDecimal deductible) { this.deductible = deductible; }

    public BigDecimal getCoverageLimit() { return coverageLimit; }

    public void setCoverageLimit(BigDecimal coverageLimit) { this.coverageLimit = coverageLimit; }

    public Set<Vehicle> getVehicles() { return vehicles; }

    public void setVehicles(Set<Vehicle> vehicles) { this.vehicles = vehicles; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public static Policy create() { return new Policy(); }

}
