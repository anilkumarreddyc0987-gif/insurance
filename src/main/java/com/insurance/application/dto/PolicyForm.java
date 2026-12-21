package com.insurance.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.insurance.application.enums.PaymentStatus;
import com.insurance.application.enums.PolicyStatus;
import com.insurance.application.enums.ServiceType;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

/** Create a policy for an existing customer. The policy number and ACTIVE status are set by the service. */
public class PolicyForm {

    @NotNull(message = "Start date is required")
    private LocalDate startDate = LocalDate.now();

    @NotNull(message = "Expiry date is required")
    private LocalDate expiryDate = LocalDate.now().plusYears(1);

    @NotNull(message = "Premium is required")
    @DecimalMin(value = "0.01", message = "Premium must be greater than zero")
    @Digits(integer = 8, fraction = 2, message = "Enter a valid premium")
    private BigDecimal premiumAmount;

    private PolicyStatus status = PolicyStatus.ACTIVE;

    @NotNull(message = "Select the payment status")
    private PaymentStatus paymentStatus = PaymentStatus.PAID;

    @NotEmpty(message = "Select at least one type of cover")
    private List<ServiceType> coverageTypes = new ArrayList<>();

    private List<ServiceType> exclusions = new ArrayList<>();

    @NotNull(message = "Deductible is required (use 0 for none)")
    @DecimalMin(value = "0", message = "Deductible cannot be negative")
    @Digits(integer = 8, fraction = 2, message = "Enter a valid deductible")
    private BigDecimal deductible = new BigDecimal("250.00");

    @NotNull(message = "Coverage limit is required")
    @DecimalMin(value = "0.01", message = "Coverage limit must be greater than zero")
    @Digits(integer = 10, fraction = 2, message = "Enter a valid coverage limit")
    private BigDecimal coverageLimit = new BigDecimal("20000.00");

    @NotEmpty(message = "Select at least one vehicle")
    private List<Long> vehicleIds = new ArrayList<>();

    public PolicyStatus getStatus() { return status; }

    public void setStatus(PolicyStatus status) { this.status = status == null ? PolicyStatus.ACTIVE : status; }

    public LocalDate getStartDate() { return startDate; }

    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public LocalDate getExpiryDate() { return expiryDate; }

    public void setExpiryDate(LocalDate expiryDate) { this.expiryDate = expiryDate; }

    public BigDecimal getPremiumAmount() { return premiumAmount; }

    public void setPremiumAmount(BigDecimal premiumAmount) { this.premiumAmount = premiumAmount; }

    public PaymentStatus getPaymentStatus() { return paymentStatus; }

    public void setPaymentStatus(PaymentStatus paymentStatus) { this.paymentStatus = paymentStatus; }

    public List<ServiceType> getCoverageTypes() { return coverageTypes; }

    public void setCoverageTypes(List<ServiceType> coverageTypes) { this.coverageTypes = coverageTypes; }

    public List<ServiceType> getExclusions() { return exclusions; }

    public void setExclusions(List<ServiceType> exclusions) { this.exclusions = exclusions; }

    public BigDecimal getDeductible() { return deductible; }

    public void setDeductible(BigDecimal deductible) { this.deductible = deductible; }

    public BigDecimal getCoverageLimit() { return coverageLimit; }

    public void setCoverageLimit(BigDecimal coverageLimit) { this.coverageLimit = coverageLimit; }

    public List<Long> getVehicleIds() { return vehicleIds; }

    public void setVehicleIds(List<Long> vehicleIds) { this.vehicleIds = vehicleIds; }
}
