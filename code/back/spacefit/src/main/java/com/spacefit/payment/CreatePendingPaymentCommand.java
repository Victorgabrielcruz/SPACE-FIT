package com.spacefit.payment;

import java.math.BigDecimal;
import java.util.UUID;

/** Input supplied by a trusted Order or Sales service; Payment selects the provider. */
public record CreatePendingPaymentCommand(PaymentReferenceType referenceType, UUID referenceId,
		BigDecimal amount, UUID correlationId) {
}
