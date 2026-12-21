package com.insurance.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.insurance.application.enums.*;
import jakarta.validation.constraints.*;


public class ProviderSearchForm {

    private String city;

    private String postalCode;

    private String location;

    private ProviderCategory category;

    public String getCity() { return city; }

    public void setCity(String city) { this.city = city; }

    public String getPostalCode() { return postalCode; }

    public void setPostalCode(String postalCode) { this.postalCode = postalCode; }

    public String getLocation() { return location; }

    public void setLocation(String location) { this.location = location; }

    public ProviderCategory getCategory() { return category; }

    public void setCategory(ProviderCategory category) { this.category = category; }

}
