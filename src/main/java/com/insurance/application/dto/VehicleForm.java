package com.insurance.application.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Add a vehicle to a customer. */
public class VehicleForm {

    @NotBlank(message = "Registration is required")
    @Pattern(regexp = "^[A-Za-z0-9 ]{2,15}$", message = "Enter a valid registration")
    private String registrationNumber;

    @NotBlank(message = "Make is required")
    @Size(max = 50)
    private String make;

    @NotBlank(message = "Model is required")
    @Size(max = 50)
    private String model;

    @NotNull(message = "Year is required")
    @Min(value = 1980, message = "Year must be 1980 or later")
    @Max(value = 2100, message = "Enter a valid year")
    private Integer manufactureYear;

    @Size(max = 30)
    private String colour;

    public String getRegistrationNumber() { return registrationNumber; }

    public void setRegistrationNumber(String registrationNumber) { this.registrationNumber = registrationNumber; }

    public String getMake() { return make; }

    public void setMake(String make) { this.make = make; }

    public String getModel() { return model; }

    public void setModel(String model) { this.model = model; }

    public Integer getManufactureYear() { return manufactureYear; }

    public void setManufactureYear(Integer manufactureYear) { this.manufactureYear = manufactureYear; }

    public String getColour() { return colour; }

    public void setColour(String colour) { this.colour = colour; }
}
