package com.spacefit.customer.application.port;

import java.util.UUID;

@FunctionalInterface
public interface CustomerEventIdGenerator {

	UUID generate();
}
