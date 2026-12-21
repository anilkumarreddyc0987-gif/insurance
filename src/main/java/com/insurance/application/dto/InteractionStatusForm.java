package com.insurance.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.insurance.application.enums.*;
import jakarta.validation.constraints.*;


public class InteractionStatusForm {

    @NotNull(message = "Choose a status")
    private InteractionStatus newStatus;

    @Size(max = 1000)
    private String note;

    @Size(max = 2000)
    private String resolution;

    private LocalDate followUpDate;

    public InteractionStatus getNewStatus() { return newStatus; }

    public void setNewStatus(InteractionStatus newStatus) { this.newStatus = newStatus; }

    public String getNote() { return note; }

    public void setNote(String note) { this.note = note; }

    public String getResolution() { return resolution; }

    public void setResolution(String resolution) { this.resolution = resolution; }

    public LocalDate getFollowUpDate() { return followUpDate; }

    public void setFollowUpDate(LocalDate followUpDate) { this.followUpDate = followUpDate; }

}
