package com.spacefit.customer.domain.customer;

import com.spacefit.customer.domain.DomainValidationException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CustomerTest {

	private static final Instant NOW = Instant.parse("2026-09-02T12:00:00Z");

	@Test
	void createsActiveCustomerWithImmutableExternalUserReference() {
		UUID id = UUID.randomUUID();
		UUID userId = UUID.randomUUID();
		Customer customer = Customer.create(id, userId, "  Maria da Silva  ",
				PhoneNumber.of("+55 (11) 99999-9999"), NOW);

		assertEquals(id, customer.id());
		assertEquals(userId, customer.userId());
		assertEquals("Maria da Silva", customer.fullName());
		assertEquals("+5511999999999", customer.phone().value());
		assertTrue(customer.active());
		assertEquals(NOW, customer.createdAt());
		assertEquals(0, customer.version());
		assertTrue(customer.addresses().isEmpty());
	}

	@Test
	void updatesOnlyCommercialProfileFieldsAndAllowsRemovingOptionalPhone() {
		Customer customer = customer();
		Instant changedAt = NOW.plusSeconds(10);

		customer.updateProfile("  Maria Souza  ", null, changedAt);

		assertEquals("Maria Souza", customer.fullName());
		assertNull(customer.phone());
		assertEquals(changedAt, customer.updatedAt());
		assertTrue(customer.active());
	}

	@Test
	void rejectsInvalidNameVersionAndTimestamps() {
		assertThrows(DomainValidationException.class,
				() -> Customer.create(UUID.randomUUID(), UUID.randomUUID(), "A", null, NOW));
		assertThrows(DomainValidationException.class,
				() -> Customer.restore(UUID.randomUUID(), UUID.randomUUID(), "Maria", null, true,
						NOW, NOW.minusSeconds(1), 0, List.of()));
		assertThrows(DomainValidationException.class,
				() -> Customer.restore(UUID.randomUUID(), UUID.randomUUID(), "Maria", null, true,
						NOW, NOW, -1, List.of()));
	}

	@Test
	void inactiveCustomerCannotCheckoutAndCanBeReactivated() {
		Customer customer = customer();

		customer.deactivate(NOW.plusSeconds(1));

		assertFalse(customer.active());
		assertThrows(InactiveCustomerException.class, customer::requireActiveForCheckout);

		customer.activate(NOW.plusSeconds(2));
		assertTrue(customer.active());
		customer.requireActiveForCheckout();
	}

	private static Customer customer() {
		return Customer.create(UUID.randomUUID(), UUID.randomUUID(), "Maria da Silva",
				PhoneNumber.of("11999999999"), NOW);
	}
}
