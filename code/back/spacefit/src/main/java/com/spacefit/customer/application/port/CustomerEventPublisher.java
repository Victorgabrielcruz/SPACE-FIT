package com.spacefit.customer.application.port;

import com.spacefit.customer.event.CustomerEvent;

@FunctionalInterface
public interface CustomerEventPublisher {

	void publish(CustomerEvent event);
}
