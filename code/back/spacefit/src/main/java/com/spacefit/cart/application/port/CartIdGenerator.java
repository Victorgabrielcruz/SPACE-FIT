package com.spacefit.cart.application.port;

import java.util.UUID;

@FunctionalInterface
public interface CartIdGenerator {

	UUID generate();
}
