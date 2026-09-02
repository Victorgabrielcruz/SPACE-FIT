package com.spacefit.customer;

import java.util.Objects;
import java.util.UUID;

/** Immutable public address value copied into an Order at checkout. */
public record AddressSnapshot(UUID addressId, String recipientName, String postalCode, String street,
		String number, String complement, String neighborhood, String city, String state, String country) {

	public AddressSnapshot {
		addressId = Objects.requireNonNull(addressId, "Address id is required");
		recipientName = Objects.requireNonNull(recipientName, "Recipient name is required");
		postalCode = Objects.requireNonNull(postalCode, "Postal code is required");
		street = Objects.requireNonNull(street, "Street is required");
		number = Objects.requireNonNull(number, "Address number is required");
		neighborhood = Objects.requireNonNull(neighborhood, "Neighborhood is required");
		city = Objects.requireNonNull(city, "City is required");
		state = Objects.requireNonNull(state, "State is required");
		country = Objects.requireNonNull(country, "Country is required");
	}
}
