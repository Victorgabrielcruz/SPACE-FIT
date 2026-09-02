package com.spacefit.customer.domain.customer;

import com.spacefit.customer.domain.CustomerDomainException;

public final class InactiveCustomerException extends CustomerDomainException {

	public InactiveCustomerException() {
		super("Inactive customer cannot perform checkout");
	}
}
