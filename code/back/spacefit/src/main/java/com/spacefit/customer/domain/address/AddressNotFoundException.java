package com.spacefit.customer.domain.address;

import com.spacefit.customer.domain.CustomerDomainException;

import java.util.UUID;

public final class AddressNotFoundException extends CustomerDomainException {

	public AddressNotFoundException(UUID addressId) {
		super("Address not found: " + addressId);
	}
}
