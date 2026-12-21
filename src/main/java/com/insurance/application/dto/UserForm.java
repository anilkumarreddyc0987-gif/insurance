package com.insurance.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.insurance.application.enums.*;
import jakarta.validation.constraints.*;


public class UserForm {

    @NotBlank
    @Pattern(regexp = "^[A-Za-z0-9._-]{3,50}$", message = "3-50 letters, digits, dot, dash or underscore")
    private String username;

    @NotBlank
    @Size(max = 100)
    private String fullName;

    @NotBlank
    @Email
    @Size(max = 150)
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 10, max = 72, message = "Password must be 10 to 72 characters")
    private String password;

    @NotBlank(message = "Select a role")
    private String role;

    public String getUsername() { return username; }

    public void setUsername(String username) { this.username = username; }

    public String getFullName() { return fullName; }

    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }

    public void setEmail(String email) { this.email = email; }

    public String getPassword() { return password; }

    public void setPassword(String password) { this.password = password; }

    public String getRole() { return role; }

    public void setRole(String role) { this.role = role; }

}
