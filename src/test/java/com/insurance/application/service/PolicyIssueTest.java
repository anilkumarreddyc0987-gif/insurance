package com.insurance.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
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
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import com.insurance.application.entity.Customer;
import com.insurance.application.entity.InsuranceProduct;
import com.insurance.application.entity.Policy;
import com.insurance.application.entity.Vehicle;
import com.insurance.application.enums.InsuranceCategory;
import com.insurance.application.enums.PaymentStatus;
import com.insurance.application.enums.PolicyStatus;
import com.insurance.application.exception.BusinessRuleException;
import com.insurance.application.repository.CustomerRepository;
import com.insurance.application.repository.InsuranceProductRepository;
import com.insurance.application.repository.PolicyRepository;
import com.insurance.application.repository.VehicleRepository;
import com.insurance.application.service.impl.PolicyServiceImpl;

/** Issuing insurance from the catalogue: the product's terms are copied onto the customer's policy. */
class PolicyIssueTest {

    private final CustomerRepository customers = mock(CustomerRepository.class);
    private final PolicyRepository policies = mock(PolicyRepository.class);
    private final VehicleRepository vehicles = mock(VehicleRepository.class);
    private final InsuranceProductRepository products = mock(InsuranceProductRepository.class);
    private PolicyServiceImpl service;
    private Customer customer;
    private Vehicle vehicle;

    private InsuranceProduct product(long id, InsuranceCategory category, String name, boolean active) {
        InsuranceProduct p = InsuranceProduct.create();
        ReflectionTestUtils.setField(p, "id", id);
        p.setCode(name.toUpperCase().replace(' ', '-'));
        p.setCategory(category);
        p.setName(name);
        p.setCoverageTypes("THEFT,TOWING");
        p.setExclusions("WINDSCREEN");
        p.setDeductible(new BigDecimal("250.00"));
        p.setCoverageLimit(new BigDecimal("20000.00"));
        p.setBasePremium(new BigDecimal("620.00"));
        p.setTermMonths(12);
        p.setActive(active);
        when(products.findById(id)).thenReturn(Optional.of(p));
        return p;
    }

    @BeforeEach
    void setUp() {
        service = new PolicyServiceImpl(customers, policies, vehicles, mock(AuditService.class), products);
        customer = Customer.create();
        ReflectionTestUtils.setField(customer, "id", 1L);
        vehicle = Vehicle.create();
        ReflectionTestUtils.setField(vehicle, "id", 3L);
        vehicle.setCustomer(customer);
        when(customers.findById(1L)).thenReturn(Optional.of(customer));
        when(vehicles.findAllById(List.of(3L))).thenReturn(List.of(vehicle));
        when(policies.save(any(Policy.class))).thenAnswer(inv -> {
            Policy saved = inv.getArgument(0, Policy.class);
            ReflectionTestUtils.setField(saved, "id", 20L);
            return saved;
        });
    }

    @Test
    @DisplayName("A vehicle product is issued with its terms copied and the vehicle attached")
    void vehicleProductIssued() {
        product(1L, InsuranceCategory.VEHICLE, "Motor Standard", true);
        service.issue(1L, 1L, List.of(3L), LocalDate.of(2026, 1, 1), PaymentStatus.PAID);
        ArgumentCaptor<Policy> captor = ArgumentCaptor.forClass(Policy.class);
        verify(policies).save(captor.capture());
        Policy p = captor.getValue();
        assertThat(p.getCategory()).isEqualTo(InsuranceCategory.VEHICLE);
        assertThat(p.getProductName()).isEqualTo("Motor Standard");
        assertThat(p.getStatus()).isEqualTo(PolicyStatus.ACTIVE);
        assertThat(p.getExpiryDate()).isEqualTo(LocalDate.of(2027, 1, 1));
        assertThat(p.getPremiumAmount()).isEqualByComparingTo("620.00");
        assertThat(p.getCoverageTypes()).isEqualTo("THEFT,TOWING");
        assertThat(p.getVehicles()).containsExactly(vehicle);
        assertThat(p.getPolicyNumber()).isEqualTo("POL-2020");
    }

    @Test
    @DisplayName("A health product needs no vehicle")
    void healthNeedsNoVehicle() {
        product(2L, InsuranceCategory.HEALTH, "Health Essential", true);
        service.issue(1L, 2L, List.of(), LocalDate.now(), PaymentStatus.PENDING);
        ArgumentCaptor<Policy> captor = ArgumentCaptor.forClass(Policy.class);
        verify(policies).save(captor.capture());
        assertThat(captor.getValue().getVehicles()).isEmpty();
        assertThat(captor.getValue().getCategory()).isEqualTo(InsuranceCategory.HEALTH);
    }

    @Test
    @DisplayName("A vehicle product without a vehicle, or a withdrawn product, is refused")
    void refusals() {
        product(1L, InsuranceCategory.VEHICLE, "Motor Standard", true);
        product(9L, InsuranceCategory.VEHICLE, "Old Motor", false);
        assertThatThrownBy(() -> service.issue(1L, 1L, List.of(), LocalDate.now(), PaymentStatus.PAID))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("select at least one vehicle");
        assertThatThrownBy(() -> service.issue(1L, 9L, List.of(3L), LocalDate.now(), PaymentStatus.PAID))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("not available");
        verify(policies, never()).save(any());
    }

    @Test
    @DisplayName("The same active insurance cannot be issued twice to the same customer and vehicle")
    void duplicateRefused() {
        product(1L, InsuranceCategory.VEHICLE, "Motor Standard", true);
        Policy active = Policy.create();
        active.setStatus(PolicyStatus.ACTIVE);
        active.setProductName("Motor Standard");
        active.setExpiryDate(LocalDate.now().plusMonths(6));
        active.setVehicles(Set.of(vehicle));
        when(policies.findByCustomerIdOrderByExpiryDateDesc(1L)).thenReturn(List.of(active));
        assertThatThrownBy(() -> service.issue(1L, 1L, List.of(3L), LocalDate.now(), PaymentStatus.PAID))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("already has an active");
    }
}
