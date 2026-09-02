package com.spacefit.customer.domain.address;

import com.spacefit.customer.domain.CustomerDomainException;

public final class AddressOwnershipException extends CustomerDomainException {

	public AddressOwnershipException() {
		super("Address does not belong to the customer");
	}
}
