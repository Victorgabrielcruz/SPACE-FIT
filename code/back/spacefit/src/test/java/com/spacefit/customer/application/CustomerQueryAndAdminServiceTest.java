package com.spacefit.customer.application;

import com.spacefit.customer.AddressSnapshot;
import com.spacefit.customer.CustomerCheckoutView;
import com.spacefit.customer.application.model.CustomerAdminView;
import com.spacefit.customer.application.model.CustomerSearchCriteria;
import com.spacefit.customer.application.model.PageRequest;
import com.spacefit.customer.application.model.PageResult;
import com.spacefit.customer.application.port.AddressRepository;
import com.spacefit.customer.application.port.CustomerRepository;
import com.spacefit.customer.domain.address.Address;
import com.spacefit.customer.domain.address.AddressNotFoundException;
import com.spacefit.customer.domain.address.BrazilianState;
import com.spacefit.customer.domain.address.PostalCode;
import com.spacefit.customer.domain.customer.Customer;
import com.spacefit.customer.domain.customer.InactiveCustomerException;
import com.spacefit.shared.CurrentActor;
import com.spacefit.shared.CurrentActorView;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CustomerQueryAndAdminServiceTest {

	private static final Instant NOW = Instant.parse("2026-09-02T12:00:00Z");

	@Test
	void exposesMinimalCheckoutViewsAndScopedAddressSnapshot() {
		Customer customer = customer(true);
		Address address = address(customer.id());
		CustomerRepository customers = mock(CustomerRepository.class);
		AddressRepository addresses = mock(AddressRepository.class);
		when(customers.findById(customer.id())).thenReturn(Optional.of(customer));
		when(addresses.findByCustomerIdAndId(customer.id(), address.id())).thenReturn(Optional.of(address));
		CustomerQueryService service = new CustomerQueryService(customers, addresses);

		CustomerCheckoutView checkout = service.getForCheckout(customer.id());
		AddressSnapshot snapshot = service.getAddressForCheckout(customer.id(), address.id());

		assertEquals(customer.id(), checkout.customerId());
		assertEquals("Maria da Silva", checkout.displayName());
		assertEquals(address.id(), snapshot.addressId());
		verify(addresses).findByCustomerIdAndId(customer.id(), address.id());
	}

	@Test
	void findsMinimalCustomerSummaryByExternalUserId() {
		Customer customer = customer(true);
		CustomerRepository customers = mock(CustomerRepository.class);
		when(customers.findByUserId(customer.userId())).thenReturn(Optional.of(customer));

		var result = new CustomerQueryService(customers, mock(AddressRepository.class))
				.findByUserId(customer.userId()).orElseThrow();

		assertEquals(customer.id(), result.customerId());
		assertEquals(customer.fullName(), result.displayName());
	}

	@Test
	void blocksInactiveCustomerBeforeCheckoutLookup() {
		Customer customer = customer(false);
		CustomerRepository customers = mock(CustomerRepository.class);
		AddressRepository addresses = mock(AddressRepository.class);
		when(customers.findById(customer.id())).thenReturn(Optional.of(customer));
		CustomerQueryService service = new CustomerQueryService(customers, addresses);

		assertThrows(InactiveCustomerException.class, () -> service.getForCheckout(customer.id()));
		assertThrows(InactiveCustomerException.class,
				() -> service.getAddressForCheckout(customer.id(), UUID.randomUUID()));
	}

	@Test
	void neverReturnsAddressOwnedByAnotherCustomer() {
		Customer customer = customer(true);
		UUID foreignAddressId = UUID.randomUUID();
		CustomerRepository customers = mock(CustomerRepository.class);
		AddressRepository addresses = mock(AddressRepository.class);
		when(customers.findById(customer.id())).thenReturn(Optional.of(customer));
		when(addresses.findByCustomerIdAndId(customer.id(), foreignAddressId)).thenReturn(Optional.empty());

		assertThrows(AddressNotFoundException.class,
				() -> new CustomerQueryService(customers, addresses)
						.getAddressForCheckout(customer.id(), foreignAddressId));
	}

	@Test
	void adminListIsPaginatedAndRequiresReadAllAuthority() {
		Customer customer = customer(true);
		CustomerRepository customers = mock(CustomerRepository.class);
		CustomerSearchCriteria criteria = new CustomerSearchCriteria("Maria", true);
		PageRequest page = new PageRequest(0, 20);
		when(customers.search(criteria, page)).thenReturn(new PageResult<>(List.of(customer), 0, 20, 1));
		CustomerAdminService service = new CustomerAdminService(customers,
				authorization(customer.userId(), "CUSTOMER_READ_ALL"));

		PageResult<CustomerAdminView> result = service.list(criteria, page);

		assertEquals(1, result.totalElements());
		assertEquals(customer.userId(), result.content().getFirst().userId());
	}

	@Test
	void adminGetsCustomerDetailWithReadAllAuthority() {
		Customer customer = customer(true);
		CustomerRepository customers = mock(CustomerRepository.class);
		when(customers.findById(customer.id())).thenReturn(Optional.of(customer));
		CustomerAdminService service = new CustomerAdminService(customers,
				authorization(customer.userId(), "CUSTOMER_READ_ALL"));

		CustomerAdminView result = service.get(customer.id());

		assertEquals(customer.id(), result.id());
		assertEquals(customer.userId(), result.userId());
	}

	@Test
	void adminAccessIsDeniedWithoutAuthority() {
		CustomerRepository customers = mock(CustomerRepository.class);
		CustomerAdminService service = new CustomerAdminService(customers,
				authorization(UUID.randomUUID(), "CUSTOMER_READ_OWN"));

		assertThrows(CustomerAccessDeniedException.class,
				() -> service.list(new CustomerSearchCriteria(null, null), new PageRequest(0, 20)));
	}

	private static CustomerActorAuthorization authorization(UUID userId, String authority) {
		CurrentActor actor = mock(CurrentActor.class);
		when(actor.find()).thenReturn(Optional.of(new CurrentActorView(userId, Set.of(authority))));
		return new CustomerActorAuthorization(actor);
	}

	private static Customer customer(boolean active) {
		Customer customer = Customer.create(UUID.randomUUID(), UUID.randomUUID(), "Maria da Silva", null, NOW);
		if (!active) {
			customer.deactivate(NOW.plusSeconds(1));
		}
		return customer;
	}

	private static Address address(UUID customerId) {
		return Address.create(UUID.randomUUID(), customerId, "Casa", "Maria da Silva",
				PostalCode.of("01310-100"), "Avenida Paulista", "1000", null, "Bela Vista",
				"São Paulo", BrazilianState.SP, "BR", NOW);
	}
}
