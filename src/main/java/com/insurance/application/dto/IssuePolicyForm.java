package com.insurance.application.dto;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.insurance.application.enums.PaymentStatus;

import jakarta.validation.constraints.NotNull;

/** Issue a catalogue insurance product to an existing customer. */
public class IssuePolicyForm {

    @NotNull(message = "Select an insurance product")
    private Long productId;

    @NotNull(message = "Start date is required")
    private LocalDate startDate = LocalDate.now();

    @NotNull(message = "Select the payment status")
    private PaymentStatus paymentStatus = PaymentStatus.PAID;

    private List<Long> vehicleIds = new ArrayList<>();

    public Long getProductId() { return productId; }

    public void setProductId(Long productId) { this.productId = productId; }

    public LocalDate getStartDate() { return startDate; }

    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public PaymentStatus getPaymentStatus() { return paymentStatus; }

    public void setPaymentStatus(PaymentStatus paymentStatus) { this.paymentStatus = paymentStatus; }

    public List<Long> getVehicleIds() { return vehicleIds; }

    public void setVehicleIds(List<Long> vehicleIds) { this.vehicleIds = vehicleIds == null ? new ArrayList<>() : vehicleIds; }
}
