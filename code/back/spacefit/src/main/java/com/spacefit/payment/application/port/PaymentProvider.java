package com.spacefit.payment.application.port;

import com.spacefit.payment.PaymentProviderType;

/** Internal payment-processing port. Implementations do not mutate Payment or other modules. */
public interface PaymentProvider {
	PaymentProviderType type();
	ProviderResult process(ProviderPaymentCommand command);
}
