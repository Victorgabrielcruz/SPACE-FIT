package com.spacefit.customer.application.model;

import com.spacefit.customer.domain.address.Address;

import java.time.Instant;
import java.util.UUID;

public record AddressView(UUID id, String label, String recipientName, String postalCode, String street,
		String number, String complement, String neighborhood, String city, String state, String country,
		boolean primary, Instant createdAt, Instant updatedAt) {

	public static AddressView from(Address address) {
		return new AddressView(address.id(), address.label(), address.recipientName(), address.postalCode().value(),
				address.street(), address.number(), address.complement(), address.neighborhood(), address.city(),
				address.state().name(), address.country(), address.primary(), address.createdAt(), address.updatedAt());
	}
}
