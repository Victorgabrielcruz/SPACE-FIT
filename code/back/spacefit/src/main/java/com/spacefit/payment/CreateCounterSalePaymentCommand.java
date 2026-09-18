package com.spacefit.payment;

import java.math.BigDecimal;
import java.util.UUID;

/** Trusted Sales input; provider and outcome are selected inside Payment. */
public record CreateCounterSalePaymentCommand(UUID referenceId, BigDecimal amount,
		UUID correlationId) { }
