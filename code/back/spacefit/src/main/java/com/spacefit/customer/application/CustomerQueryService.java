package com.spacefit.customer.application;

import com.spacefit.customer.AddressSnapshot;
import com.spacefit.customer.CustomerCheckoutView;
import com.spacefit.customer.CustomerQueryApi;
import com.spacefit.customer.CustomerSummary;
import com.spacefit.customer.application.port.AddressRepository;
import com.spacefit.customer.application.port.CustomerRepository;
import com.spacefit.customer.domain.address.Address;
import com.spacefit.customer.domain.address.AddressNotFoundException;
import com.spacefit.customer.domain.customer.Customer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
public class CustomerQueryService implements CustomerQueryApi {

	private final CustomerRepository customers;
	private final AddressRepository addresses;

	public CustomerQueryService(CustomerRepository customers, AddressRepository addresses) {
		this.customers = customers;
		this.addresses = addresses;
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<CustomerSummary> findByUserId(UUID userId) {
		Objects.requireNonNull(userId, "User id is required");
		return customers.findByUserId(userId)
				.map(customer -> new CustomerSummary(customer.id(), customer.fullName(), customer.active()));
	}

	@Override
	@Transactional(readOnly = true)
	public CustomerCheckoutView getForCheckout(UUID customerId) {
		Customer customer = customer(customerId);
		customer.requireActiveForCheckout();
		return new CustomerCheckoutView(customer.id(), customer.fullName(),
				customer.phone() == null ? null : customer.phone().value());
	}

	@Override
	@Transactional(readOnly = true)
	public AddressSnapshot getAddressForCheckout(UUID customerId, UUID addressId) {
		Customer customer = customer(customerId);
		customer.requireActiveForCheckout();
		Address address = addresses.findByCustomerIdAndId(customerId,
				Objects.requireNonNull(addressId, "Address id is required"))
				.orElseThrow(() -> new AddressNotFoundException(addressId));
		return address.snapshot();
	}

	private Customer customer(UUID customerId) {
		Objects.requireNonNull(customerId, "Customer id is required");
		return customers.findById(customerId).orElseThrow(() -> new CustomerNotFoundException(customerId));
	}
}
