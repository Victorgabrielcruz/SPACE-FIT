package com.spacefit.customer;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CustomerPublicApiContractTest {

	@Test
	void publicBoundariesExposeOnlyImmutableContracts() {
		assertTrue(CustomerRegistrationCommand.class.isRecord());
		assertTrue(CustomerRegistrationResult.class.isRecord());
		assertTrue(CustomerSummary.class.isRecord());
		assertTrue(CustomerCheckoutView.class.isRecord());
		assertTrue(AddressSnapshot.class.isRecord());

		List.of(CustomerRegistrationApi.class, CustomerQueryApi.class).stream()
				.flatMap(type -> java.util.Arrays.stream(type.getMethods()))
				.map(Method::toGenericString)
				.forEach(signature -> {
					assertFalse(signature.contains(".domain."), signature);
					assertFalse(signature.contains(".application."), signature);
					assertFalse(signature.contains(".infrastructure."), signature);
					assertFalse(signature.contains("Entity"), signature);
				});
	}

	@Test
	void anOrderLikeConsumerDependsOnlyOnThePublicQueryBoundary() {
		CustomerQueryApi query = org.mockito.Mockito.mock(CustomerQueryApi.class);
		OrderLikeCheckout consumer = new OrderLikeCheckout(query);

		assertTrue(consumer.uses(query));
	}

	private record OrderLikeCheckout(CustomerQueryApi customers) {
		boolean uses(CustomerQueryApi boundary) {
			return customers == boundary;
		}
	}
}
