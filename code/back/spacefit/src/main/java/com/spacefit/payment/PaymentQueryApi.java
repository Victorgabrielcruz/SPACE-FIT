package com.spacefit.payment;

import java.util.Optional;
import java.util.UUID;

/** Read-only cross-module boundary; consumers never receive the aggregate or JPA entity. */
public interface PaymentQueryApi {

	Optional<PaymentView> findById(UUID paymentId);
}
