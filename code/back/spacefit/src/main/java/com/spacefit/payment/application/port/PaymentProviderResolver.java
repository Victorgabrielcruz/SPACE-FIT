package com.spacefit.payment.application.port;

import com.spacefit.payment.PaymentProviderType;
import com.spacefit.payment.PaymentReferenceType;

/** Server-controlled provider choice for a new Payment only. */
@FunctionalInterface
public interface PaymentProviderResolver {
	PaymentProviderType resolve(PaymentReferenceType referenceType);
}
