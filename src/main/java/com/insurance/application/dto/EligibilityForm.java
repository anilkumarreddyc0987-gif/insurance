package com.insurance.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.insurance.application.enums.*;
import jakarta.validation.constraints.*;


public class EligibilityForm {

    @NotNull(message = "Select a customer")
    private Long customerId;

    @NotNull(message = "Select a policy")
    private Long policyId;

    @NotNull(message = "Select a vehicle")
    private Long vehicleId;

    @NotNull(message = "Select a service")
    private ServiceType serviceType;

    public Long getCustomerId() { return customerId; }

    public void setCustomerId(Long customerId) { this.customerId = customerId; }

    public Long getPolicyId() { return policyId; }

    public void setPolicyId(Long policyId) { this.policyId = policyId; }

    public Long getVehicleId() { return vehicleId; }

    public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }

    public ServiceType getServiceType() { return serviceType; }

    public void setServiceType(ServiceType serviceType) { this.serviceType = serviceType; }

}
