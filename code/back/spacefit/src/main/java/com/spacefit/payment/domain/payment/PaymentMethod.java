package com.spacefit.payment.domain.payment;

/** Method used by one attempt; the Payment provider is selected by the server. */
public enum PaymentMethod {
	FAKE,
	CREDIT_CARD,
	DEBIT_CARD,
	PIX
}
