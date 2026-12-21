package com.insurance.application.service;

import com.insurance.application.dto.PolicyForm;

public interface PolicyService {

    /** Creates an ACTIVE policy for the customer and returns its id. */
    Long create(Long customerId, PolicyForm form);

    /** As {@link #create(Long, PolicyForm)} with a chosen policy number (null generates one). */
    Long create(Long customerId, PolicyForm form, String policyNumber);

    /** Updates the terms of an existing policy (the policy number and owner never change). */
    void update(Long policyId, PolicyForm form);

    /**
     * Issues a policy to the customer from a catalogue product: the product's terms are copied onto the policy.
     * Vehicle products need at least one of the customer's vehicles; other insurance types need none.
     */
    Long issue(Long customerId, Long productId, java.util.List<Long> vehicleIds, java.time.LocalDate startDate,
               com.insurance.application.enums.PaymentStatus paymentStatus);
}
