package com.spacefit.customer.infrastructure.persistence;

import com.spacefit.customer.application.port.AddressRepository;
import com.spacefit.customer.domain.address.Address;
import com.spacefit.customer.domain.address.BrazilianState;
import com.spacefit.customer.domain.address.PostalCode;
import com.spacefit.customer.domain.customer.Customer;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CustomerPersistenceAdaptersTest {

	private static final Instant NOW = Instant.parse("2026-09-02T12:00:00Z");

	@Test
	void customerAdapterUsesDedicatedPessimisticLockQuery() {
		SpringDataCustomerRepository springData = mock(SpringDataCustomerRepository.class);
		Customer customer = customer();
		when(springData.findByUserIdForUpdate(customer.userId()))
				.thenReturn(Optional.of(new CustomerEntity(customer)));

		Customer locked = new CustomerRepositoryAdapter(springData, mock(jakarta.persistence.EntityManager.class))
				.findByUserIdForUpdate(customer.userId()).orElseThrow();

		assertEquals(customer.id(), locked.id());
		verify(springData).findByUserIdForUpdate(customer.userId());
	}

	@Test
	void addressReadsAreAlwaysScopedByCustomerId() {
		SpringDataAddressRepository springData = mock(SpringDataAddressRepository.class);
		Address address = address(UUID.randomUUID(), false, NOW);
		when(springData.findByCustomerIdAndId(address.customerId(), address.id()))
				.thenReturn(Optional.of(new AddressEntity(address)));
		AddressRepository adapter = new AddressRepositoryAdapter(springData);

		Address result = adapter.findByCustomerIdAndId(address.customerId(), address.id()).orElseThrow();

		assertEquals(address.id(), result.id());
		verify(springData).findByCustomerIdAndId(address.customerId(), address.id());
	}

	@Test
	void primaryReplacementClearsOldPrimaryBeforeSavingNewState() {
		SpringDataAddressRepository springData = mock(SpringDataAddressRepository.class);
		UUID customerId = UUID.randomUUID();
		Address oldPrimary = address(customerId, false, NOW);
		Address newPrimary = address(customerId, true, NOW.plusSeconds(1));
		when(springData.findById(any())).thenReturn(Optional.empty());
		when(springData.saveAllAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));
		AddressRepositoryAdapter adapter = new AddressRepositoryAdapter(springData);

		List<Address> saved = adapter.saveAll(List.of(oldPrimary, newPrimary));

		assertEquals(2, saved.size());
		InOrder order = inOrder(springData);
		order.verify(springData).clearPrimary(customerId);
		order.verify(springData).saveAllAndFlush(any());
	}

	@Test
	void bulkSaveRejectsAddressesFromDifferentCustomers() {
		SpringDataAddressRepository springData = mock(SpringDataAddressRepository.class);
		Address first = address(UUID.randomUUID(), false, NOW);
		Address second = address(UUID.randomUUID(), true, NOW);

		assertThrows(IllegalArgumentException.class,
				() -> new AddressRepositoryAdapter(springData).saveAll(List.of(first, second)));
	}

	private static Customer customer() {
		return Customer.create(UUID.randomUUID(), UUID.randomUUID(), "Maria da Silva", null, NOW);
	}

	private static Address address(UUID customerId, boolean primary, Instant now) {
		return Address.restore(UUID.randomUUID(), customerId, "Casa", "Maria da Silva",
				PostalCode.of("01310-100"), "Avenida Paulista", "1000", null, "Bela Vista",
				"São Paulo", BrazilianState.SP, "BR", primary, now, now);
	}
}
