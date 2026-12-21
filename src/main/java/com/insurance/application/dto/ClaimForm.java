package com.insurance.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.insurance.application.enums.*;
import jakarta.validation.constraints.*;

/** Claim registration form. */
public class ClaimForm {

    @NotNull(message = "Select a customer")
    private Long customerId;

    @NotNull(message = "Select a policy")
    private Long policyId;

    @NotNull(message = "Select a vehicle")
    private Long vehicleId;

    @NotNull(message = "Select the type of cover being claimed")
    private ServiceType serviceType;

    @NotNull(message = "Incident date is required")
    @PastOrPresent(message = "Incident date cannot be in the future")
    private LocalDate incidentDate;

    @NotBlank(message = "Description is required")
    @Size(max = 2000, message = "Description must be 2000 characters or fewer")
    private String description;

    @NotNull(message = "Requested amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
    @Digits(integer = 10, fraction = 2)
    private BigDecimal requestedAmount;

    private Long assignedToId;

    public Long getCustomerId() { return customerId; }

    public void setCustomerId(Long customerId) { this.customerId = customerId; }

    public Long getPolicyId() { return policyId; }

    public void setPolicyId(Long policyId) { this.policyId = policyId; }

    public Long getVehicleId() { return vehicleId; }

    public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }

    public ServiceType getServiceType() { return serviceType; }

    public void setServiceType(ServiceType serviceType) { this.serviceType = serviceType; }

    public LocalDate getIncidentDate() { return incidentDate; }

    public void setIncidentDate(LocalDate incidentDate) { this.incidentDate = incidentDate; }

    public String getDescription() { return description; }

    public void setDescription(String description) { this.description = description; }

    public BigDecimal getRequestedAmount() { return requestedAmount; }

    public void setRequestedAmount(BigDecimal requestedAmount) { this.requestedAmount = requestedAmount; }

    public Long getAssignedToId() { return assignedToId; }

    public void setAssignedToId(Long assignedToId) { this.assignedToId = assignedToId; }

}
