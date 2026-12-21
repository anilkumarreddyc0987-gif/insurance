package com.insurance.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import com.insurance.application.dto.ImportReport;
import com.insurance.application.entity.Customer;
import com.insurance.application.entity.Policy;
import com.insurance.application.entity.Vehicle;
import com.insurance.application.enums.MasterDataType;
import com.insurance.application.enums.PaymentStatus;
import com.insurance.application.enums.PolicyStatus;
import com.insurance.application.exception.BusinessRuleException;
import com.insurance.application.repository.CustomerRepository;
import com.insurance.application.repository.PolicyRepository;
import com.insurance.application.repository.VehicleRepository;
import com.insurance.application.service.impl.MasterDataServiceImpl;

import jakarta.validation.Validation;

/** Bulk upload rules: policies are inserted when new, updated when changed and skipped when identical. */
class MasterDataServiceTest {

    private static final String HEADER = "policy_number,customer_number,status,start_date,expiry_date,premium_amount,"
            + "payment_status,coverage_types,exclusions,deductible,coverage_limit,vehicle_registrations\n";

    private final CustomerRepository customers = mock(CustomerRepository.class);
    private final VehicleRepository vehicles = mock(VehicleRepository.class);
    private final PolicyRepository policies = mock(PolicyRepository.class);
    private final CustomerService customerService = mock(CustomerService.class);
    private final PolicyService policyService = mock(PolicyService.class);
    private final com.insurance.application.repository.InsuranceProductRepository productRepo =
            mock(com.insurance.application.repository.InsuranceProductRepository.class);
    private MasterDataServiceImpl service;
    private Customer customer;
    private Policy existing;

    @BeforeEach
    void setUp() {
        service = new MasterDataServiceImpl(Validation.buildDefaultValidatorFactory().getValidator(), customers, vehicles,
                policies, productRepo,
                customerService, policyService, mock(AuditService.class));
        customer = Customer.create();
        ReflectionTestUtils.setField(customer, "id", 1L);
        Vehicle vehicle = Vehicle.create();
        ReflectionTestUtils.setField(vehicle, "id", 3L);
        vehicle.setCustomer(customer);
        when(customers.findByCustomerNumberIgnoreCase("CUST-1")).thenReturn(Optional.of(customer));
        when(vehicles.findByRegistrationNumberIgnoreCase("AB21 CDE")).thenReturn(Optional.of(vehicle));

        existing = Policy.create();
        ReflectionTestUtils.setField(existing, "id", 9L);
        existing.setPolicyNumber("POL-1");
        existing.setCustomer(customer);
        existing.setStatus(PolicyStatus.ACTIVE);
        existing.setStartDate(LocalDate.of(2026, 1, 1));
        existing.setExpiryDate(LocalDate.of(2026, 12, 31));
        existing.setPremiumAmount(new BigDecimal("640.00"));
        existing.setPaymentStatus(PaymentStatus.PAID);
        existing.setCoverageTypes("ACCIDENT_REPAIR,THEFT");
        existing.setExclusions(null);
        existing.setDeductible(new BigDecimal("250.00"));
        existing.setCoverageLimit(new BigDecimal("20000.00"));
        existing.setVehicles(Set.of(vehicle));
    }

    private ImportReport run(String row, boolean commit) {
        return service.process(MasterDataType.POLICIES,
                new MockMultipartFile("file", "policies.csv", "text/csv", (HEADER + row).getBytes()), commit);
    }

    private static final String ROW = "POL-1,CUST-1,ACTIVE,2026-01-01,2026-12-31,%s,PAID,ACCIDENT_REPAIR|THEFT,,250.00,20000.00,ab21  cde";

    @Test
    @DisplayName("A policy number not on the system is inserted")
    void newPolicyInserted() {
        ImportReport r = run(ROW.formatted("640.00"), true);
        assertThat(r.errors()).isEmpty();
        assertThat(r.created()).isEqualTo(1);
        assertThat(r.actions()).containsExactly("NEW");
        verify(policyService).create(eq(1L), any(), eq("POL-1"));
    }

    @Test
    @DisplayName("A duplicate policy with identical terms is skipped, not inserted again")
    void identicalPolicySkipped() {
        when(policies.findByPolicyNumberIgnoreCase("POL-1")).thenReturn(Optional.of(existing));
        ImportReport r = run(ROW.formatted("640.00"), true);
        assertThat(r.unchanged()).isEqualTo(1);
        assertThat(r.created()).isZero();
        assertThat(r.updated()).isZero();
        verify(policyService, never()).create(any(), any(), any());
        verify(policyService, never()).update(any(), any());
    }

    @Test
    @DisplayName("An existing policy whose terms changed is updated, not duplicated")
    void changedPolicyUpdated() {
        when(policies.findByPolicyNumberIgnoreCase("POL-1")).thenReturn(Optional.of(existing));
        ImportReport r = run(ROW.formatted("700.00"), true);
        assertThat(r.updated()).isEqualTo(1);
        assertThat(r.actions()).containsExactly("UPDATE");
        verify(policyService).update(eq(9L), any());
        verify(policyService, never()).create(any(), any(), any());
    }

    @Test
    @DisplayName("Validation only reports what would happen and saves nothing")
    void validateDoesNotSave() {
        when(policies.findByPolicyNumberIgnoreCase("POL-1")).thenReturn(Optional.of(existing));
        ImportReport r = run(ROW.formatted("700.00"), false);
        assertThat(r.committed()).isFalse();
        assertThat(r.updated()).isEqualTo(1);
        verify(policyService, never()).update(any(), any());
    }

    @Test
    @DisplayName("With no policy number, the same customer, dates and vehicles count as the same policy")
    void blankNumberMatchedByTerms() {
        when(policies.findByCustomerIdAndStartDateAndExpiryDate(1L, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)))
                .thenReturn(List.of(existing));
        ImportReport r = run(",CUST-1,ACTIVE,2026-01-01,2026-12-31,640.00,PAID,ACCIDENT_REPAIR|THEFT,,250.00,20000.00,AB21 CDE", true);
        assertThat(r.unchanged()).isEqualTo(1);
        verify(policyService, never()).create(any(), any(), any());
    }

    @Test
    @DisplayName("A policy that belongs to another customer is refused")
    void otherCustomersPolicyRefused() {
        Customer other = Customer.create();
        ReflectionTestUtils.setField(other, "id", 2L);
        existing.setCustomer(other);
        when(policies.findByPolicyNumberIgnoreCase("POL-1")).thenReturn(Optional.of(existing));
        ImportReport r = run(ROW.formatted("640.00"), true);
        assertThat(r.errors()).hasSize(1);
        assertThat(r.errors().get(0).message()).contains("different customer");
        assertThat(r.committed()).isFalse();
    }

    @Test
    @DisplayName("If any row is bad, nothing is saved, including the good rows")
    void anyErrorBlocksEverything() {
        String good = ROW.formatted("640.00").replace("POL-1", "POL-5");
        String bad = "POL-6,CUST-NONE,ACTIVE,2026-01-01,2026-12-31,640.00,PAID,THEFT,,250.00,20000.00,AB21 CDE";
        ImportReport r = run(good + "\n" + bad, true);
        assertThat(r.errors()).extracting(e -> e.row()).containsExactly(3);
        assertThat(r.committed()).isFalse();
        verify(policyService, never()).create(any(), any(), any());
    }

    @Test
    @DisplayName("The same policy number twice in one file is an error")
    void duplicateInsideFile() {
        ImportReport r = run(ROW.formatted("640.00") + "\n" + ROW.formatted("650.00"), false);
        assertThat(r.errors()).hasSize(1);
        assertThat(r.errors().get(0).message()).contains("more than once");
    }

    @Test
    @DisplayName("Files with missing columns or the wrong type are rejected with a clear message")
    void badFilesRejected() {
        assertThatThrownBy(() -> service.process(MasterDataType.POLICIES,
                new MockMultipartFile("file", "p.csv", "text/csv", "policy_number\nPOL-1\n".getBytes()), false))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("missing required column");
        assertThatThrownBy(() -> service.process(MasterDataType.POLICIES,
                new MockMultipartFile("file", "p.xlsx", "application/octet-stream", new byte[] {1}), false))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining(".csv");
    }

    private static final String PRODUCT_HEADER = "code,category,name,description,coverage_types,exclusions,deductible,coverage_limit,base_premium,term_months,active\n";

    private ImportReport runProducts(String row, boolean commit) {
        return service.process(MasterDataType.PRODUCTS,
                new MockMultipartFile("file", "products.csv", "text/csv", (PRODUCT_HEADER + row).getBytes()), commit);
    }

    private com.insurance.application.entity.InsuranceProduct storedProduct() {
        var p = com.insurance.application.entity.InsuranceProduct.create();
        p.setCode("HEALTH-ESSENTIAL");
        p.setCategory(com.insurance.application.enums.InsuranceCategory.HEALTH);
        p.setName("Health Essential");
        p.setDescription("Hospital stays");
        p.setCoverageTypes("INPATIENT,OUTPATIENT");
        p.setExclusions(null);
        p.setDeductible(new BigDecimal("100.00"));
        p.setCoverageLimit(new BigDecimal("50000.00"));
        p.setBasePremium(new BigDecimal("540.00"));
        p.setTermMonths(12);
        p.setActive(true);
        return p;
    }

    private static final String PRODUCT_ROW = "HEALTH-ESSENTIAL,HEALTH,Health Essential,Hospital stays,INPATIENT|OUTPATIENT,,100.00,50000.00,%s,12,true";

    @Test
    @DisplayName("A new insurance product is added to the catalogue")
    void newProductAdded() {
        ImportReport r = runProducts(PRODUCT_ROW.formatted("540.00"), true);
        assertThat(r.errors()).isEmpty();
        assertThat(r.created()).isEqualTo(1);
        verify(productRepo).save(any());
    }

    @Test
    @DisplayName("An identical product is skipped and a changed one is updated in place")
    void productUpsert() {
        var stored = storedProduct();
        when(productRepo.findByCodeIgnoreCase("HEALTH-ESSENTIAL")).thenReturn(Optional.of(stored));
        ImportReport same = runProducts(PRODUCT_ROW.formatted("540.00"), true);
        assertThat(same.unchanged()).isEqualTo(1);
        verify(productRepo, never()).save(any());

        ImportReport changed = runProducts(PRODUCT_ROW.formatted("575.00"), true);
        assertThat(changed.updated()).isEqualTo(1);
        assertThat(stored.getBasePremium()).isEqualByComparingTo("575.00");
        verify(productRepo).save(stored);
    }

    @Test
    @DisplayName("Vehicle products accept only the known vehicle covers; other types accept benefit names")
    void productCoverRules() {
        ImportReport bad = runProducts("MOTOR-X,VEHICLE,Motor X,,FLYING_CARPET,,100,1000,100,12,true", false);
        assertThat(bad.errors()).hasSize(1);
        assertThat(bad.errors().get(0).message()).contains("Coverage types must be one of");
        ImportReport ok = runProducts("LIFE-X,LIFE,Life X,,DEATH_BENEFIT|CRITICAL_ILLNESS,,0,100000,300,12,true", false);
        assertThat(ok.errors()).isEmpty();
    }
}
