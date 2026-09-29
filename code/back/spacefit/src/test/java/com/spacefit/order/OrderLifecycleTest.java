package com.spacefit.order;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OrderLifecycleTest {
	@Test
	void permitsOnlyCanonicalTransitions() {
		assertTrue(OrderLifecycle.PENDING_PAYMENT.canTransitionTo(OrderLifecycle.IN_PREPARATION));
		assertTrue(OrderLifecycle.PENDING_PAYMENT.canTransitionTo(OrderLifecycle.CANCELLED));
		assertTrue(OrderLifecycle.IN_PREPARATION.canTransitionTo(OrderLifecycle.SHIPPED));
		assertTrue(OrderLifecycle.IN_PREPARATION.canTransitionTo(OrderLifecycle.CANCELLED));
		assertTrue(OrderLifecycle.SHIPPED.canTransitionTo(OrderLifecycle.DELIVERED));
		for (OrderLifecycle state : OrderLifecycle.values()) {
			assertFalse(state.canTransitionTo(state));
		}
		assertThrows(IllegalStateException.class, () ->
				OrderLifecycle.PAID.requireTransitionTo(OrderLifecycle.SHIPPED));
		assertThrows(IllegalStateException.class, () ->
				OrderLifecycle.SHIPPED.requireTransitionTo(OrderLifecycle.CANCELLED));
		assertThrows(IllegalStateException.class, () ->
				OrderLifecycle.DELIVERED.requireTransitionTo(OrderLifecycle.SHIPPED));
		assertThrows(IllegalStateException.class, () ->
				OrderLifecycle.IN_PREPARATION.requireTransitionTo(null));
	}
}
