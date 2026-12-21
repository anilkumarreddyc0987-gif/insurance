package com.insurance.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.insurance.application.enums.*;
import jakarta.validation.constraints.*;


public class InteractionForm {

    @NotNull(message = "Select a customer")
    private Long customerId;

    @NotNull(message = "Select a channel")
    private InteractionChannel channel;

    @NotNull(message = "Select a category")
    private InteractionCategory category;

    @NotBlank(message = "Subject is required")
    @Size(max = 150)
    private String subject;

    @NotBlank(message = "Describe the concern")
    @Size(max = 2000)
    private String concern;

    private Long assignedToId;

    @FutureOrPresent(message = "Follow-up date cannot be in the past")
    private LocalDate followUpDate;

    public Long getCustomerId() { return customerId; }

    public void setCustomerId(Long customerId) { this.customerId = customerId; }

    public InteractionChannel getChannel() { return channel; }

    public void setChannel(InteractionChannel channel) { this.channel = channel; }

    public InteractionCategory getCategory() { return category; }

    public void setCategory(InteractionCategory category) { this.category = category; }

    public String getSubject() { return subject; }

    public void setSubject(String subject) { this.subject = subject; }

    public String getConcern() { return concern; }

    public void setConcern(String concern) { this.concern = concern; }

    public Long getAssignedToId() { return assignedToId; }

    public void setAssignedToId(Long assignedToId) { this.assignedToId = assignedToId; }

    public LocalDate getFollowUpDate() { return followUpDate; }

    public void setFollowUpDate(LocalDate followUpDate) { this.followUpDate = followUpDate; }

}
