package com.insurance.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.insurance.application.enums.*;
import jakarta.validation.constraints.*;


public class ProviderForm {

    @NotBlank
    @Size(max = 120)
    private String name;

    @NotNull(message = "Select a category")
    private ProviderCategory category;

    @NotBlank
    @Size(max = 200)
    private String addressLine;

    @NotBlank
    @Size(max = 80)
    private String city;

    @NotBlank
    @Size(max = 12)
    private String postalCode;

    @NotBlank
    @Pattern(regexp = "^[0-9 +()-]{6,20}$", message = "Enter a valid phone number")
    private String phone;

    @Email
    @Size(max = 150)
    private String email;

    @NotBlank
    @Size(max = 120)
    private String workingHours;

    private boolean inNetwork;

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public ProviderCategory getCategory() { return category; }

    public void setCategory(ProviderCategory category) { this.category = category; }

    public String getAddressLine() { return addressLine; }

    public void setAddressLine(String addressLine) { this.addressLine = addressLine; }

    public String getCity() { return city; }

    public void setCity(String city) { this.city = city; }

    public String getPostalCode() { return postalCode; }

    public void setPostalCode(String postalCode) { this.postalCode = postalCode; }

    public String getPhone() { return phone; }

    public void setPhone(String phone) { this.phone = phone; }

    public String getEmail() { return email; }

    public void setEmail(String email) { this.email = email; }

    public String getWorkingHours() { return workingHours; }

    public void setWorkingHours(String workingHours) { this.workingHours = workingHours; }

    public boolean isInNetwork() { return inNetwork; }

    public void setInNetwork(boolean inNetwork) { this.inNetwork = inNetwork; }

}
