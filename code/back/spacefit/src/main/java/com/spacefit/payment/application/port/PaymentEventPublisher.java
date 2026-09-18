package com.spacefit.payment.application.port;

import com.spacefit.payment.events.PaymentEvent;

/** Publishes internal Payment facts inside the aggregate transaction. */
public interface PaymentEventPublisher {
	void publish(PaymentEvent event);
}
