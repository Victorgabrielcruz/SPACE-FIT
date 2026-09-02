package com.spacefit.customer.application;

import com.spacefit.customer.CustomerRegistrationCommand;
import com.spacefit.customer.CustomerRegistrationResult;
import com.spacefit.customer.application.port.CustomerEventIdGenerator;
import com.spacefit.customer.application.port.CustomerEventPublisher;
import com.spacefit.customer.application.port.CustomerIdGenerator;
import com.spacefit.customer.application.port.CustomerRepository;
import com.spacefit.customer.domain.customer.Customer;
import com.spacefit.customer.domain.customer.PhoneNumber;
import com.spacefit.customer.event.CustomerCreatedEvent;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CustomerRegistrationServiceTest {

	private static final Instant NOW = Instant.parse("2026-09-02T12:00:00Z");
	private static final UUID EVENT_ID = UUID.fromString("74ba3a57-bb58-4aed-9a02-1748478f9cf2");

	@Test
	void createsCustomerForUserWithNormalizedProfile() {
		CustomerRepository repository = repositorySavingItsArgument();
		UUID customerId = UUID.randomUUID();
		UUID userId = UUID.randomUUID();
		UUID correlationId = UUID.randomUUID();
		CustomerEventPublisher publisher = mock(CustomerEventPublisher.class);
		CustomerRegistrationService service = service(repository, () -> customerId, () -> EVENT_ID, publisher);

		CustomerRegistrationResult result = service.register(new CustomerRegistrationCommand(userId,
				"  Maria da Silva  ", "+55 (11) 99999-9999", correlationId));

		assertEquals(customerId, result.customerId());
		assertEquals(userId, result.userId());
		ArgumentCaptor<CustomerCreatedEvent> event = ArgumentCaptor.forClass(CustomerCreatedEvent.class);
		InOrder persistenceBeforePublication = inOrder(repository, publisher);
		persistenceBeforePublication.verify(repository).save(any(Customer.class));
		persistenceBeforePublication.verify(publisher).publish(event.capture());
		assertEquals(EVENT_ID, event.getValue().eventId());
		assertEquals(correlationId, event.getValue().correlationId());
		assertEquals(customerId, event.getValue().payload().customerId());
		assertEquals(userId, event.getValue().payload().userId());
		assertEquals(NOW, event.getValue().payload().createdAt());
	}

	@Test
	void repeatedCompatibleRegistrationIsIdempotent() {
		CustomerRepository repository = mock(CustomerRepository.class);
		UUID userId = UUID.randomUUID();
		Customer existing = Customer.create(UUID.randomUUID(), userId, "Maria da Silva",
				PhoneNumber.of("11999999999"), NOW);
		when(repository.findByUserId(userId)).thenReturn(Optional.of(existing));
		CustomerIdGenerator ids = mock(CustomerIdGenerator.class);
		CustomerEventIdGenerator eventIds = mock(CustomerEventIdGenerator.class);
		CustomerEventPublisher events = mock(CustomerEventPublisher.class);

		CustomerRegistrationResult result = service(repository, ids, eventIds, events)
				.register(command(userId, " Maria da Silva ", "(11) 99999-9999"));

		assertEquals(existing.id(), result.customerId());
		verify(repository, never()).save(any());
		verify(ids, never()).generate();
		verify(eventIds, never()).generate();
		verify(events, never()).publish(any());
	}

	@Test
	void repeatedRegistrationWithDifferentProfileReturnsConflict() {
		CustomerRepository repository = mock(CustomerRepository.class);
		UUID userId = UUID.randomUUID();
		Customer existing = Customer.create(UUID.randomUUID(), userId, "Maria da Silva", null, NOW);
		when(repository.findByUserId(userId)).thenReturn(Optional.of(existing));
		CustomerEventPublisher events = mock(CustomerEventPublisher.class);

		assertThrows(CustomerAlreadyExistsException.class,
				() -> service(repository, UUID::randomUUID, UUID::randomUUID, events)
						.register(command(userId, "Outra Pessoa", null)));
		verify(repository, never()).save(any());
		verify(events, never()).publish(any());
	}

	@Test
	void doesNotPublishWhenPersistenceFails() {
		CustomerRepository repository = mock(CustomerRepository.class);
		when(repository.findByUserId(any())).thenReturn(Optional.empty());
		when(repository.save(any())).thenThrow(new IllegalStateException("database unavailable"));
		CustomerEventPublisher events = mock(CustomerEventPublisher.class);

		assertThrows(IllegalStateException.class,
				() -> service(repository, UUID::randomUUID, UUID::randomUUID, events)
						.register(command(UUID.randomUUID(), "Maria da Silva", null)));
		verify(events, never()).publish(any());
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
		return service(repository, ids, () -> EVENT_ID, event -> { });
	}

	private static CustomerRegistrationService service(CustomerRepository repository, CustomerIdGenerator ids,
			CustomerEventIdGenerator eventIds, CustomerEventPublisher events) {
		return new CustomerRegistrationService(repository, ids, eventIds, events,
				Clock.fixed(NOW, ZoneOffset.UTC));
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
