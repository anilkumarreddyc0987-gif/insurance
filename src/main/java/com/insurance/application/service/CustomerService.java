package com.insurance.application.service;

import java.util.List;

import com.insurance.application.dto.CustomerForm;
import com.insurance.application.dto.CustomerSearchForm;
import com.insurance.application.dto.VehicleForm;
import com.insurance.application.dto.Views.CustomerDetail;
import com.insurance.application.dto.Views.CustomerSummary;

public interface CustomerService {

    /** Searches by the chosen field (CUSTOMER_ID, NAME, POLICY, MOBILE, EMAIL, VEHICLE) or all of them (ANY). */
    List<CustomerSummary> search(CustomerSearchForm form);

    CustomerDetail getDetail(Long id);

    /** Registers a new customer and returns the new id. */
    Long create(CustomerForm form);

    /** As {@link #create(CustomerForm)} with a chosen customer number (null generates one). */
    Long create(CustomerForm form, String customerNumber);

    CustomerForm getForm(Long id);

    void update(Long id, CustomerForm form);

    Long addVehicle(Long customerId, VehicleForm form);
}
