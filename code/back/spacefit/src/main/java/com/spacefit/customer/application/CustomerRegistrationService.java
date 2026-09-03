package com.spacefit.customer.application;

import com.spacefit.customer.CustomerRegistrationApi;
import com.spacefit.customer.CustomerRegistrationCommand;
import com.spacefit.customer.CustomerRegistrationResult;
import com.spacefit.customer.application.port.CustomerIdGenerator;
import com.spacefit.customer.application.port.CustomerEventIdGenerator;
import com.spacefit.customer.application.port.CustomerEventPublisher;
import com.spacefit.customer.application.port.CustomerRepository;
import com.spacefit.customer.domain.customer.Customer;
import com.spacefit.customer.domain.customer.PhoneNumber;
import com.spacefit.customer.domain.DomainValidationException;
import com.spacefit.customer.event.CustomerCreatedEvent;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
public class CustomerRegistrationService implements CustomerRegistrationApi {

	private final CustomerRepository customers;
	private final CustomerIdGenerator ids;
	private final CustomerEventIdGenerator eventIds;
	private final CustomerEventPublisher events;
	private final Clock clock;

	public CustomerRegistrationService(CustomerRepository customers, CustomerIdGenerator ids,
			CustomerEventIdGenerator eventIds, CustomerEventPublisher events, Clock clock) {
		this.customers = customers;
		this.ids = ids;
		this.eventIds = eventIds;
		this.events = events;
		this.clock = clock;
	}

	@Override
	@Transactional(noRollbackFor = {DomainValidationException.class, CustomerAlreadyExistsException.class})
	public CustomerRegistrationResult register(CustomerRegistrationCommand command) {
		Objects.requireNonNull(command, "Customer registration command is required");
		Instant now = clock.instant();
		PhoneNumber requestedPhone = optionalPhone(command.phone());
		Optional<Customer> existing = customers.findByUserId(command.userId());
		if (existing.isPresent()) {
			Customer persisted = existing.get();
			Customer requested = Customer.create(persisted.id(), command.userId(), command.fullName(),
					requestedPhone, now);
			if (!persisted.fullName().equals(requested.fullName())
					|| !Objects.equals(persisted.phone(), requested.phone())) {
				throw new CustomerAlreadyExistsException(command.userId());
			}
			return new CustomerRegistrationResult(persisted.id(), persisted.userId());
		}

		Customer created = Customer.create(ids.generate(), command.userId(), command.fullName(), requestedPhone, now);
		Customer saved = customers.save(created);
		events.publish(CustomerCreatedEvent.create(eventIds.generate(), command.correlationId(),
				saved.id(), saved.userId(), saved.createdAt()));
		return new CustomerRegistrationResult(saved.id(), saved.userId());
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<UUID> findCustomerIdByUserId(UUID userId) {
		Objects.requireNonNull(userId, "User id is required");
		return customers.findByUserId(userId).map(Customer::id);
	}

	private static PhoneNumber optionalPhone(String value) {
		return value == null || value.isBlank() ? null : PhoneNumber.of(value);
	}
}
