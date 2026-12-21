package com.insurance.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.insurance.application.enums.*;
import jakarta.validation.constraints.*;


public class PasswordResetForm {

    @NotBlank(message = "Password is required")
    @Size(min = 10, max = 72, message = "Password must be 10 to 72 characters")
    private String password;

    public String getPassword() { return password; }

    public void setPassword(String password) { this.password = password; }

}
