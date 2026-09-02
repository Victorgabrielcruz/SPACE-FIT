package com.spacefit.customer.application.model;

public record AddressInput(String label, String recipientName, String postalCode, String street,
		String number, String complement, String neighborhood, String city, String state, String country) {
}
