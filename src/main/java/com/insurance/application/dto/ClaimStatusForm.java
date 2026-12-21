package com.insurance.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.insurance.application.enums.*;
import jakarta.validation.constraints.*;


public class ClaimStatusForm {

    @NotNull(message = "Choose a new status")
    private ClaimStatus newStatus;

    @DecimalMin(value = "0.00")
    @Digits(integer = 10, fraction = 2)
    private BigDecimal approvedAmount;

    @Size(max = 1000)
    private String remarks;

    public ClaimStatus getNewStatus() { return newStatus; }

    public void setNewStatus(ClaimStatus newStatus) { this.newStatus = newStatus; }

    public BigDecimal getApprovedAmount() { return approvedAmount; }

    public void setApprovedAmount(BigDecimal approvedAmount) { this.approvedAmount = approvedAmount; }

    public String getRemarks() { return remarks; }

    public void setRemarks(String remarks) { this.remarks = remarks; }

}
