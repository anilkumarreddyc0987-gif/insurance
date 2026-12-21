package com.insurance.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.insurance.application.enums.*;
import jakarta.validation.constraints.*;


public class CommentForm {

    @NotBlank(message = "Comment cannot be empty")
    @Size(max = 2000)
    private String text;

    public String getText() { return text; }

    public void setText(String text) { this.text = text; }

}
