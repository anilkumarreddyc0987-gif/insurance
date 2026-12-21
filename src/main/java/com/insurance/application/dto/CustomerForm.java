package com.insurance.application.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Create or edit a customer. */
public class CustomerForm {

    @NotBlank(message = "First name is required")
    @Size(max = 60, message = "First name must be 60 characters or fewer")
    private String firstName;

    @NotBlank(message = "Last name is required")
    @Size(max = 60, message = "Last name must be 60 characters or fewer")
    private String lastName;

    @NotBlank(message = "Mobile number is required")
    @Pattern(regexp = "^[0-9 +()-]{7,20}$", message = "Enter a valid mobile number")
    private String mobile;

    @NotBlank(message = "Email is required")
    @Email(message = "Enter a valid email address")
    @Size(max = 150, message = "Email must be 150 characters or fewer")
    private String email;

    @NotBlank(message = "Address is required")
    @Size(max = 200, message = "Address must be 200 characters or fewer")
    private String addressLine;

    @NotBlank(message = "City is required")
    @Size(max = 80, message = "City must be 80 characters or fewer")
    private String city;

    @NotBlank(message = "Postcode is required")
    @Pattern(regexp = "^[A-Za-z0-9 ]{3,12}$", message = "Enter a valid postcode")
    private String postalCode;

    // ---- Optional on registration: insurance products to issue, and the first vehicle (for vehicle insurance) ----
    private java.util.List<Long> productIds = new java.util.ArrayList<>();

    private java.time.LocalDate policyStartDate = java.time.LocalDate.now();

    private com.insurance.application.enums.PaymentStatus paymentStatus = com.insurance.application.enums.PaymentStatus.PAID;

    @Pattern(regexp = "^$|^[A-Za-z0-9 ]{2,15}$", message = "Enter a valid vehicle registration")
    private String vehicleRegistration;

    @Size(max = 50)
    private String vehicleMake;

    @Size(max = 50)
    private String vehicleModel;

    private Integer vehicleYear;

    @Size(max = 30)
    private String vehicleColour;

    public java.util.List<Long> getProductIds() { return productIds; }

    public void setProductIds(java.util.List<Long> productIds) { this.productIds = productIds == null ? new java.util.ArrayList<>() : productIds; }

    public java.time.LocalDate getPolicyStartDate() { return policyStartDate; }

    public void setPolicyStartDate(java.time.LocalDate policyStartDate) { this.policyStartDate = policyStartDate; }

    public com.insurance.application.enums.PaymentStatus getPaymentStatus() { return paymentStatus; }

    public void setPaymentStatus(com.insurance.application.enums.PaymentStatus paymentStatus) { this.paymentStatus = paymentStatus; }

    public String getVehicleRegistration() { return vehicleRegistration; }

    public void setVehicleRegistration(String vehicleRegistration) { this.vehicleRegistration = vehicleRegistration; }

    public String getVehicleMake() { return vehicleMake; }

    public void setVehicleMake(String vehicleMake) { this.vehicleMake = vehicleMake; }

    public String getVehicleModel() { return vehicleModel; }

    public void setVehicleModel(String vehicleModel) { this.vehicleModel = vehicleModel; }

    public Integer getVehicleYear() { return vehicleYear; }

    public void setVehicleYear(Integer vehicleYear) { this.vehicleYear = vehicleYear; }

    public String getVehicleColour() { return vehicleColour; }

    public void setVehicleColour(String vehicleColour) { this.vehicleColour = vehicleColour; }

    public String getFirstName() { return firstName; }

    public void setFirstName(String firstName) { this.firstName = firstName; }

    public String getLastName() { return lastName; }

    public void setLastName(String lastName) { this.lastName = lastName; }

    public String getMobile() { return mobile; }

    public void setMobile(String mobile) { this.mobile = mobile; }

    public String getEmail() { return email; }

    public void setEmail(String email) { this.email = email; }

    public String getAddressLine() { return addressLine; }

    public void setAddressLine(String addressLine) { this.addressLine = addressLine; }

    public String getCity() { return city; }

    public void setCity(String city) { this.city = city; }

    public String getPostalCode() { return postalCode; }

    public void setPostalCode(String postalCode) { this.postalCode = postalCode; }
}
