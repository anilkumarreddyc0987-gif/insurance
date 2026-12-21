package com.insurance.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.insurance.application.enums.*;
import jakarta.validation.constraints.*;


public class ClaimSearchForm {

    private String claimNumber;

    private String customerNumber;

    private String policyNumber;

    private String registration;

    private ClaimStatus status;

    public String getClaimNumber() { return claimNumber; }

    public void setClaimNumber(String claimNumber) { this.claimNumber = claimNumber; }

    public String getCustomerNumber() { return customerNumber; }

    public void setCustomerNumber(String customerNumber) { this.customerNumber = customerNumber; }

    public String getPolicyNumber() { return policyNumber; }

    public void setPolicyNumber(String policyNumber) { this.policyNumber = policyNumber; }

    public String getRegistration() { return registration; }

    public void setRegistration(String registration) { this.registration = registration; }

    public ClaimStatus getStatus() { return status; }

    public void setStatus(ClaimStatus status) { this.status = status; }

}
