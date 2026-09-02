package com.spacefit.customer.application;

import com.spacefit.customer.application.model.AddAddressCommand;
import com.spacefit.customer.application.model.AddressInput;
import com.spacefit.customer.application.model.AddressView;
import com.spacefit.customer.application.model.CustomerProfileView;
import com.spacefit.customer.application.model.UpdateAddressCommand;
import com.spacefit.customer.application.model.UpdateCustomerProfileCommand;
import com.spacefit.customer.application.port.AddressRepository;
import com.spacefit.customer.application.port.CustomerRepository;
import com.spacefit.customer.domain.address.Address;
import com.spacefit.customer.domain.address.AddressNotFoundException;
import com.spacefit.customer.domain.address.BrazilianState;
import com.spacefit.customer.domain.address.PostalCode;
import com.spacefit.customer.domain.customer.Customer;
import com.spacefit.shared.CurrentActor;
import com.spacefit.shared.CurrentActorView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CustomerSelfServiceTest {

	private static final Instant CREATED_AT = Instant.parse("2026-09-02T12:00:00Z");
	private static final Instant NOW = CREATED_AT.plusSeconds(60);

	private CustomerRepository customers;
	private AddressRepository addresses;
	private Customer customer;
	private CurrentActor actor;

	@BeforeEach
	void setUp() {
		customers = mock(CustomerRepository.class);
		addresses = mock(AddressRepository.class);
		customer = Customer.create(UUID.randomUUID(), UUID.randomUUID(), "Maria da Silva", null, CREATED_AT);
		actor = mock(CurrentActor.class);
		when(customers.findByUserId(customer.userId())).thenReturn(Optional.of(customer));
		when(customers.findByUserIdForUpdate(customer.userId())).thenReturn(Optional.of(customer));
		when(customers.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
		when(addresses.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
	}

	@Test
	void getsAndUpdatesProfileFromAuthenticatedUserId() {
		allow("CUSTOMER_READ_OWN", "CUSTOMER_UPDATE_OWN");
		CustomerSelfService service = service();

		CustomerProfileView before = service.getOwnProfile();
		CustomerProfileView after = service.updateOwnProfile(
				new UpdateCustomerProfileCommand("Maria Souza", "(11) 98888-7777", UUID.randomUUID()));

		assertEquals(customer.id(), before.id());
		assertEquals("Maria Souza", after.fullName());
		assertEquals("11988887777", after.phone());
	}

	@Test
	void unauthenticatedOrUnauthorizedActorCannotReadProfile() {
		when(actor.find()).thenReturn(Optional.empty());
		assertThrows(UnauthenticatedCustomerException.class, () -> service().getOwnProfile());

		allow("ADDRESS_MANAGE_OWN");
		assertThrows(CustomerAccessDeniedException.class, () -> service().getOwnProfile());
	}

	@Test
	void addsFirstAddressAsPrimaryAndPersistsAggregateChanges() {
		allow("ADDRESS_MANAGE_OWN");
		when(addresses.findAllByCustomerId(customer.id())).thenReturn(List.of());
		CustomerSelfService service = service();

		AddressView result = service.addAddress(new AddAddressCommand(input("Casa"), false, UUID.randomUUID()));

		assertTrue(result.primary());
		ArgumentCaptor<List<Address>> saved = addressListCaptor();
		verify(addresses).saveAll(saved.capture());
		assertEquals(1, saved.getValue().size());
		assertTrue(saved.getValue().getFirst().primary());
		verify(customers).save(any(Customer.class));
	}

	@Test
	void listsAndGetsOnlyAddressesScopedToCurrentCustomer() {
		allow("CUSTOMER_READ_OWN");
		Address own = address(customer.id(), UUID.randomUUID(), true, CREATED_AT);
		UUID foreignId = UUID.randomUUID();
		when(addresses.findAllByCustomerId(customer.id())).thenReturn(List.of(own));
		when(addresses.findByCustomerIdAndId(customer.id(), own.id())).thenReturn(Optional.of(own));
		when(addresses.findByCustomerIdAndId(customer.id(), foreignId)).thenReturn(Optional.empty());
		CustomerSelfService service = service();

		assertEquals(1, service.listOwnAddresses().size());
		assertEquals(own.id(), service.getOwnAddress(own.id()).id());
		assertThrows(AddressNotFoundException.class, () -> service.getOwnAddress(foreignId));
		verify(addresses).findByCustomerIdAndId(customer.id(), foreignId);
	}

	@Test
	void updatesOnlyAddressOwnedByCurrentCustomer() {
		allow("ADDRESS_MANAGE_OWN");
		Address own = address(customer.id(), UUID.randomUUID(), true, CREATED_AT);
		when(addresses.findByCustomerIdAndId(customer.id(), own.id())).thenReturn(Optional.of(own));

		AddressView updated = service().updateAddress(
				new UpdateAddressCommand(own.id(), input("Trabalho"), UUID.randomUUID()));

		assertEquals("Trabalho", updated.label());
		assertEquals(NOW, updated.updatedAt());
		verify(addresses).save(own);
	}

	@Test
	void foreignAddressIsHiddenForEverySelfServiceOperation() {
		allow("CUSTOMER_READ_OWN", "ADDRESS_MANAGE_OWN");
		UUID foreignAddressId = UUID.randomUUID();
		when(addresses.findByCustomerIdAndId(customer.id(), foreignAddressId)).thenReturn(Optional.empty());
		when(addresses.findAllByCustomerId(customer.id())).thenReturn(List.of());
		CustomerSelfService service = service();

		assertThrows(AddressNotFoundException.class, () -> service.getOwnAddress(foreignAddressId));
		assertThrows(AddressNotFoundException.class, () -> service.updateAddress(
				new UpdateAddressCommand(foreignAddressId, input("Casa"), UUID.randomUUID())));
		assertThrows(AddressNotFoundException.class,
				() -> service.deleteAddress(foreignAddressId, UUID.randomUUID()));
		assertThrows(AddressNotFoundException.class,
				() -> service.setPrimaryAddress(foreignAddressId, UUID.randomUUID()));
		verify(addresses, org.mockito.Mockito.times(2))
				.findByCustomerIdAndId(customer.id(), foreignAddressId);
	}

	@Test
	void settingPrimaryDemotesPreviousAddressUnderCustomerLock() {
		allow("ADDRESS_MANAGE_OWN");
		Address first = address(customer.id(), UUID.randomUUID(), true, CREATED_AT);
		Address second = address(customer.id(), UUID.randomUUID(), false, CREATED_AT.plusSeconds(1));
		when(addresses.findAllByCustomerId(customer.id())).thenReturn(List.of(first, second));

		AddressView selected = service().setPrimaryAddress(second.id(), UUID.randomUUID());

		assertTrue(selected.primary());
		assertFalse(first.primary());
		verify(customers).findByUserIdForUpdate(customer.userId());
		verify(addresses).saveAll(any());
	}

	@Test
	void deletingPrimaryPromotesOldestRemainingAddress() {
		allow("ADDRESS_MANAGE_OWN");
		Address oldest = address(customer.id(), UUID.randomUUID(), false, CREATED_AT);
		Address primary = address(customer.id(), UUID.randomUUID(), true, CREATED_AT.plusSeconds(1));
		when(addresses.findAllByCustomerId(customer.id())).thenReturn(List.of(oldest, primary));

		service().deleteAddress(primary.id(), UUID.randomUUID());

		assertTrue(oldest.primary());
		verify(addresses).deleteByCustomerIdAndId(customer.id(), primary.id());
		verify(addresses).saveAll(any());
	}

	private CustomerSelfService service() {
		return new CustomerSelfService(customers, addresses, new CustomerActorAuthorization(actor),
				UUID::randomUUID, Clock.fixed(NOW, ZoneOffset.UTC));
	}

	private void allow(String... authorities) {
		when(actor.find()).thenReturn(Optional.of(new CurrentActorView(customer.userId(), Set.of(authorities))));
	}

	private static AddressInput input(String label) {
		return new AddressInput(label, "Maria da Silva", "01310-100", "Avenida Paulista", "1000",
				null, "Bela Vista", "São Paulo", "SP", "BR");
	}

	private static Address address(UUID customerId, UUID id, boolean primary, Instant createdAt) {
		return Address.restore(id, customerId, "Casa", "Maria da Silva", PostalCode.of("01310-100"),
				"Avenida Paulista", "1000", null, "Bela Vista", "São Paulo", BrazilianState.SP,
				"BR", primary, createdAt, createdAt);
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static ArgumentCaptor<List<Address>> addressListCaptor() {
		return (ArgumentCaptor) ArgumentCaptor.forClass(List.class);
	}
}
