package com.spacefit.customer.application;

import com.spacefit.customer.application.model.AddAddressCommand;
import com.spacefit.customer.application.model.AddressInput;
import com.spacefit.customer.application.model.AddressView;
import com.spacefit.customer.application.model.CustomerProfileView;
import com.spacefit.customer.application.model.UpdateAddressCommand;
import com.spacefit.customer.application.model.UpdateCustomerProfileCommand;
import com.spacefit.customer.application.port.AddressRepository;
import com.spacefit.customer.application.port.CustomerIdGenerator;
import com.spacefit.customer.application.port.CustomerRepository;
import com.spacefit.customer.domain.address.Address;
import com.spacefit.customer.domain.address.AddressNotFoundException;
import com.spacefit.customer.domain.address.BrazilianState;
import com.spacefit.customer.domain.address.PostalCode;
import com.spacefit.customer.domain.customer.Customer;
import com.spacefit.customer.domain.customer.PhoneNumber;
import com.spacefit.shared.CurrentActorView;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
public class CustomerSelfService {

	private final CustomerRepository customers;
	private final AddressRepository addresses;
	private final CustomerActorAuthorization authorization;
	private final CustomerIdGenerator ids;
	private final Clock clock;

	public CustomerSelfService(CustomerRepository customers, AddressRepository addresses,
			CustomerActorAuthorization authorization, CustomerIdGenerator ids, Clock clock) {
		this.customers = customers;
		this.addresses = addresses;
		this.authorization = authorization;
		this.ids = ids;
		this.clock = clock;
	}

	@Transactional(readOnly = true)
	public CustomerProfileView getOwnProfile() {
		CurrentActorView actor = authorization.require(CustomerActorAuthorization.CUSTOMER_READ_OWN);
		return CustomerProfileView.from(currentCustomer(actor.userId()));
	}

	@Transactional
	public CustomerProfileView updateOwnProfile(UpdateCustomerProfileCommand command) {
		Objects.requireNonNull(command, "Profile update command is required");
		CurrentActorView actor = authorization.require(CustomerActorAuthorization.CUSTOMER_UPDATE_OWN);
		Customer customer = currentCustomerForUpdate(actor.userId());
		customer.updateProfile(command.fullName(), optionalPhone(command.phone()), clock.instant());
		return CustomerProfileView.from(customers.save(customer));
	}

	@Transactional(readOnly = true)
	public List<AddressView> listOwnAddresses() {
		CurrentActorView actor = authorization.require(CustomerActorAuthorization.CUSTOMER_READ_OWN);
		Customer customer = currentCustomer(actor.userId());
		return addresses.findAllByCustomerId(customer.id()).stream().map(AddressView::from).toList();
	}

	@Transactional(readOnly = true)
	public AddressView getOwnAddress(UUID addressId) {
		CurrentActorView actor = authorization.require(CustomerActorAuthorization.CUSTOMER_READ_OWN);
		Customer customer = currentCustomer(actor.userId());
		return AddressView.from(scopedAddress(customer.id(), addressId));
	}

	@Transactional
	public AddressView addAddress(AddAddressCommand command) {
		Objects.requireNonNull(command, "Add address command is required");
		CurrentActorView actor = authorization.require(CustomerActorAuthorization.ADDRESS_MANAGE_OWN);
		Customer customer = hydratedCurrentCustomerForUpdate(actor.userId());
		Instant now = clock.instant();
		Address address = createAddress(ids.generate(), customer.id(), command.address(), now);
		customer.addAddress(address, command.primary(), now);
		addresses.saveAll(customer.addresses());
		customers.save(customer);
		return AddressView.from(address);
	}

	@Transactional
	public AddressView updateAddress(UpdateAddressCommand command) {
		Objects.requireNonNull(command, "Update address command is required");
		CurrentActorView actor = authorization.require(CustomerActorAuthorization.ADDRESS_MANAGE_OWN);
		Customer customer = currentCustomerForUpdate(actor.userId());
		Address address = scopedAddress(customer.id(), command.addressId());
		updateAddress(address, command.address(), clock.instant());
		return AddressView.from(addresses.save(address));
	}

	@Transactional
	public void deleteAddress(UUID addressId, UUID correlationId) {
		Objects.requireNonNull(correlationId, "Correlation id is required");
		CurrentActorView actor = authorization.require(CustomerActorAuthorization.ADDRESS_MANAGE_OWN);
		Customer customer = hydratedCurrentCustomerForUpdate(actor.userId());
		customer.removeAddress(addressId, clock.instant());
		addresses.deleteByCustomerIdAndId(customer.id(), addressId);
		addresses.saveAll(customer.addresses());
		customers.save(customer);
	}

	@Transactional
	public AddressView setPrimaryAddress(UUID addressId, UUID correlationId) {
		Objects.requireNonNull(correlationId, "Correlation id is required");
		CurrentActorView actor = authorization.require(CustomerActorAuthorization.ADDRESS_MANAGE_OWN);
		Customer customer = hydratedCurrentCustomerForUpdate(actor.userId());
		customer.setPrimaryAddress(addressId, clock.instant());
		addresses.saveAll(customer.addresses());
		customers.save(customer);
		return AddressView.from(customer.address(addressId));
	}

	private Customer currentCustomer(UUID userId) {
		return customers.findByUserId(userId).orElseThrow(CustomerNotFoundException::forCurrentUser);
	}

	private Customer currentCustomerForUpdate(UUID userId) {
		return customers.findByUserIdForUpdate(userId).orElseThrow(CustomerNotFoundException::forCurrentUser);
	}

	private Customer hydratedCurrentCustomerForUpdate(UUID userId) {
		Customer customer = currentCustomerForUpdate(userId);
		return Customer.restore(customer.id(), customer.userId(), customer.fullName(), customer.phone(),
				customer.active(), customer.createdAt(), customer.updatedAt(), customer.version(),
				addresses.findAllByCustomerId(customer.id()));
	}

	private Address scopedAddress(UUID customerId, UUID addressId) {
		Objects.requireNonNull(addressId, "Address id is required");
		return addresses.findByCustomerIdAndId(customerId, addressId)
				.orElseThrow(() -> new AddressNotFoundException(addressId));
	}

	private static Address createAddress(UUID addressId, UUID customerId, AddressInput input, Instant now) {
		return Address.create(addressId, customerId, input.label(), input.recipientName(),
				PostalCode.of(input.postalCode()), input.street(), input.number(), input.complement(),
				input.neighborhood(), input.city(), BrazilianState.from(input.state()), input.country(), now);
	}

	private static void updateAddress(Address address, AddressInput input, Instant now) {
		address.update(input.label(), input.recipientName(), PostalCode.of(input.postalCode()), input.street(),
				input.number(), input.complement(), input.neighborhood(), input.city(),
				BrazilianState.from(input.state()), input.country(), now);
	}

	private static PhoneNumber optionalPhone(String value) {
		return value == null || value.isBlank() ? null : PhoneNumber.of(value);
	}
}
