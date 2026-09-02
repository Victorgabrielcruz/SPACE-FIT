package com.spacefit.customer.application;

import com.spacefit.customer.CustomerRegistrationCommand;
import com.spacefit.customer.CustomerRegistrationResult;
import com.spacefit.customer.application.port.CustomerIdGenerator;
import com.spacefit.customer.application.port.CustomerRepository;
import com.spacefit.customer.domain.customer.Customer;
import com.spacefit.customer.domain.customer.PhoneNumber;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CustomerRegistrationServiceTest {

	private static final Instant NOW = Instant.parse("2026-09-02T12:00:00Z");

	@Test
	void createsCustomerForUserWithNormalizedProfile() {
		CustomerRepository repository = repositorySavingItsArgument();
		UUID customerId = UUID.randomUUID();
		UUID userId = UUID.randomUUID();
		CustomerRegistrationService service = service(repository, () -> customerId);

		CustomerRegistrationResult result = service.register(command(userId, "  Maria da Silva  ",
				"+55 (11) 99999-9999"));

		assertEquals(customerId, result.customerId());
		assertEquals(userId, result.userId());
		verify(repository).save(any(Customer.class));
	}

	@Test
	void repeatedCompatibleRegistrationIsIdempotent() {
		CustomerRepository repository = mock(CustomerRepository.class);
		UUID userId = UUID.randomUUID();
		Customer existing = Customer.create(UUID.randomUUID(), userId, "Maria da Silva",
				PhoneNumber.of("11999999999"), NOW);
		when(repository.findByUserId(userId)).thenReturn(Optional.of(existing));
		CustomerIdGenerator ids = mock(CustomerIdGenerator.class);

		CustomerRegistrationResult result = service(repository, ids)
				.register(command(userId, " Maria da Silva ", "(11) 99999-9999"));

		assertEquals(existing.id(), result.customerId());
		verify(repository, never()).save(any());
		verify(ids, never()).generate();
	}

	@Test
	void repeatedRegistrationWithDifferentProfileReturnsConflict() {
		CustomerRepository repository = mock(CustomerRepository.class);
		UUID userId = UUID.randomUUID();
		Customer existing = Customer.create(UUID.randomUUID(), userId, "Maria da Silva", null, NOW);
		when(repository.findByUserId(userId)).thenReturn(Optional.of(existing));

		assertThrows(CustomerAlreadyExistsException.class,
				() -> service(repository, UUID::randomUUID)
						.register(command(userId, "Outra Pessoa", null)));
		verify(repository, never()).save(any());
	}

	@Test
	void findsCustomerIdWithoutExposingEntity() {
		CustomerRepository repository = mock(CustomerRepository.class);
		UUID userId = UUID.randomUUID();
		Customer existing = Customer.create(UUID.randomUUID(), userId, "Maria da Silva", null, NOW);
		when(repository.findByUserId(userId)).thenReturn(Optional.of(existing));

		assertEquals(Optional.of(existing.id()), service(repository, UUID::randomUUID)
				.findCustomerIdByUserId(userId));
	}

	private static CustomerRegistrationService service(CustomerRepository repository, CustomerIdGenerator ids) {
		return new CustomerRegistrationService(repository, ids, Clock.fixed(NOW, ZoneOffset.UTC));
	}

	private static CustomerRegistrationCommand command(UUID userId, String name, String phone) {
		return new CustomerRegistrationCommand(userId, name, phone, UUID.randomUUID());
	}

	private static CustomerRepository repositorySavingItsArgument() {
		CustomerRepository repository = mock(CustomerRepository.class);
		when(repository.findByUserId(any())).thenReturn(Optional.empty());
		when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
		return repository;
	}
}
