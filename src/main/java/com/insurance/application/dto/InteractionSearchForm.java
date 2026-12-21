package com.insurance.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.insurance.application.enums.*;
import jakarta.validation.constraints.*;


public class InteractionSearchForm {

    private String keyword;

    private String customerNumber;

    private InteractionStatus status;

    private InteractionCategory category;

    private Long assigneeId;

    private boolean pendingFollowUps;

    public String getKeyword() { return keyword; }

    public void setKeyword(String keyword) { this.keyword = keyword; }

    public String getCustomerNumber() { return customerNumber; }

    public void setCustomerNumber(String customerNumber) { this.customerNumber = customerNumber; }

    public InteractionStatus getStatus() { return status; }

    public void setStatus(InteractionStatus status) { this.status = status; }

    public InteractionCategory getCategory() { return category; }

    public void setCategory(InteractionCategory category) { this.category = category; }

    public Long getAssigneeId() { return assigneeId; }

    public void setAssigneeId(Long assigneeId) { this.assigneeId = assigneeId; }

    public boolean isPendingFollowUps() { return pendingFollowUps; }

    public void setPendingFollowUps(boolean pendingFollowUps) { this.pendingFollowUps = pendingFollowUps; }
}
