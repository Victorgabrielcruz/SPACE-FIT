package com.spacefit.payment.application.port;

import java.util.UUID;

@FunctionalInterface
public interface PaymentIdGenerator {
	UUID generate();
}
