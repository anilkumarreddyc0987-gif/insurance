package com.insurance.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.insurance.application.enums.*;
import jakarta.validation.constraints.*;


public class AssignForm {

    private Long assigneeId;

    public Long getAssigneeId() { return assigneeId; }

    public void setAssigneeId(Long assigneeId) { this.assigneeId = assigneeId; }

}
