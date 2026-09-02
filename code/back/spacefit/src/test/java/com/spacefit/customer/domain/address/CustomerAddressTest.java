package com.spacefit.customer.domain.address;

import com.spacefit.customer.AddressSnapshot;
import com.spacefit.customer.domain.DomainValidationException;
import com.spacefit.customer.domain.customer.Customer;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CustomerAddressTest {

	private static final Instant NOW = Instant.parse("2026-09-02T12:00:00Z");

	@Test
	void firstAddressBecomesPrimaryAutomatically() {
		Customer customer = customer();
		Address address = address(customer.id(), NOW, "Casa");

		customer.addAddress(address, NOW);

		assertTrue(address.primary());
		assertEquals(address.id(), customer.addresses().getFirst().id());
	}

	@Test
	void explicitlyPromotingAddressMaintainsOnlyOnePrimary() {
		Customer customer = customer();
		Address first = address(customer.id(), NOW, "Casa");
		Address second = address(customer.id(), NOW.plusSeconds(1), "Trabalho");
		customer.addAddress(first, NOW);

		customer.addAddress(second, true, NOW.plusSeconds(1));

		assertFalse(first.primary());
		assertTrue(second.primary());
		assertEquals(1, customer.addresses().stream().filter(Address::primary).count());
	}

	@Test
	void settingPrimaryAddressDemotesPreviousOne() {
		Customer customer = customer();
		Address first = address(customer.id(), NOW, "Casa");
		Address second = address(customer.id(), NOW.plusSeconds(1), "Trabalho");
		customer.addAddress(first, NOW);
		customer.addAddress(second, NOW.plusSeconds(1));

		customer.setPrimaryAddress(second.id(), NOW.plusSeconds(2));

		assertFalse(first.primary());
		assertTrue(second.primary());
	}

	@Test
	void removingPrimaryPromotesOldestRemainingAddress() {
		Customer customer = customer();
		Address oldest = address(customer.id(), NOW, "Casa");
		Address primary = address(customer.id(), NOW.plusSeconds(1), "Trabalho");
		Address newest = address(customer.id(), NOW.plusSeconds(2), "Família");
		customer.addAddress(oldest, NOW);
		customer.addAddress(primary, true, NOW.plusSeconds(1));
		customer.addAddress(newest, NOW.plusSeconds(2));

		customer.removeAddress(primary.id(), NOW.plusSeconds(3));

		assertTrue(oldest.primary());
		assertFalse(newest.primary());
		assertEquals(2, customer.addresses().size());
	}

	@Test
	void removingOnlyAddressLeavesCustomerWithoutPrimary() {
		Customer customer = customer();
		Address address = address(customer.id(), NOW, "Casa");
		customer.addAddress(address, NOW);

		customer.removeAddress(address.id(), NOW.plusSeconds(1));

		assertTrue(customer.addresses().isEmpty());
	}

	@Test
	void rejectsAddressOwnedByAnotherCustomerAndHidesForeignAddressAsNotFound() {
		Customer first = customer();
		Customer second = customer();
		Address foreign = address(second.id(), NOW, "Casa");

		assertThrows(AddressOwnershipException.class, () -> first.addAddress(foreign, NOW));
		assertThrows(AddressNotFoundException.class, () -> first.address(foreign.id()));
	}

	@Test
	void restoreRejectsMultiplePrimaryAddresses() {
		UUID customerId = UUID.randomUUID();
		Address first = restoredPrimary(customerId, NOW, "Casa");
		Address second = restoredPrimary(customerId, NOW.plusSeconds(1), "Trabalho");

		assertThrows(DomainValidationException.class,
				() -> Customer.restore(customerId, UUID.randomUUID(), "Maria", null, true,
						NOW, NOW, 0, List.of(first, second)));
	}

	@Test
	void checkoutSnapshotDoesNotChangeWhenAddressChangesLater() {
		Customer customer = customer();
		Address address = address(customer.id(), NOW, "Casa");
		customer.addAddress(address, NOW);
		AddressSnapshot snapshot = customer.addressSnapshotForCheckout(address.id());

		address.update("Nova casa", "Maria Souza", PostalCode.of("30130-010"), "Rua Nova",
				"20", "Apto 2", "Centro", "Belo Horizonte", BrazilianState.MG, "BR",
				NOW.plusSeconds(1));

		assertEquals("Maria da Silva", snapshot.recipientName());
		assertEquals("01310100", snapshot.postalCode());
		assertEquals("Avenida Paulista", snapshot.street());
		assertEquals("Maria Souza", address.recipientName());
	}

	@Test
	void rejectsNonBrazilianOrIncompleteAddress() {
		UUID customerId = UUID.randomUUID();
		assertThrows(DomainValidationException.class,
				() -> Address.create(UUID.randomUUID(), customerId, "Casa", "Maria", PostalCode.of("01310-100"),
						"Avenida Paulista", "1000", null, "Bela Vista", "São Paulo", BrazilianState.SP,
						"US", NOW));
		assertThrows(DomainValidationException.class,
				() -> Address.create(UUID.randomUUID(), customerId, "Casa", "Maria", PostalCode.of("01310-100"),
						" ", "1000", null, "Bela Vista", "São Paulo", BrazilianState.SP, "BR", NOW));
	}

	@Test
	void failedUpdateDoesNotPartiallyMutateAddress() {
		UUID customerId = UUID.randomUUID();
		Address address = address(customerId, NOW, "Casa");

		assertThrows(DomainValidationException.class,
				() -> address.update("Novo rótulo", "Maria Souza", PostalCode.of("30130-010"),
						" ", "20", null, "Centro", "Belo Horizonte", BrazilianState.MG, "BR",
						NOW.plusSeconds(1)));

		assertEquals("Casa", address.label());
		assertEquals("Maria da Silva", address.recipientName());
		assertEquals("Avenida Paulista", address.street());
	}

	private static Customer customer() {
		return Customer.create(UUID.randomUUID(), UUID.randomUUID(), "Maria da Silva", null, NOW);
	}

	private static Address address(UUID customerId, Instant createdAt, String label) {
		return Address.create(UUID.randomUUID(), customerId, label, "Maria da Silva",
				PostalCode.of("01310-100"), "Avenida Paulista", "1000", null,
				"Bela Vista", "São Paulo", BrazilianState.SP, "BR", createdAt);
	}

	private static Address restoredPrimary(UUID customerId, Instant createdAt, String label) {
		return Address.restore(UUID.randomUUID(), customerId, label, "Maria da Silva",
				PostalCode.of("01310-100"), "Avenida Paulista", "1000", null,
				"Bela Vista", "São Paulo", BrazilianState.SP, "BR", true, createdAt, createdAt);
	}
}
