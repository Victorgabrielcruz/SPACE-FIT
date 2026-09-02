package com.spacefit.customer.api.selfservice;

import com.spacefit.customer.application.model.AddressView;

import java.time.Instant;
import java.util.UUID;

public record AddressResponse(UUID id, String label, String recipientName, String postalCode,
		String street, String number, String complement, String neighborhood, String city, String state,
		String country, boolean primary, Instant createdAt, Instant updatedAt) {

	static AddressResponse from(AddressView view) {
		return new AddressResponse(view.id(), view.label(), view.recipientName(), view.postalCode(), view.street(),
				view.number(), view.complement(), view.neighborhood(), view.city(), view.state(), view.country(),
				view.primary(), view.createdAt(), view.updatedAt());
	}
}
