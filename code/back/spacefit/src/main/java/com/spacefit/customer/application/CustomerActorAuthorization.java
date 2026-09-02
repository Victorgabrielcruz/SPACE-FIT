package com.spacefit.customer.application;

import com.spacefit.shared.CurrentActor;
import com.spacefit.shared.CurrentActorView;
import org.springframework.stereotype.Component;

@Component
final class CustomerActorAuthorization {

	static final String CUSTOMER_READ_OWN = "CUSTOMER_READ_OWN";
	static final String CUSTOMER_UPDATE_OWN = "CUSTOMER_UPDATE_OWN";
	static final String ADDRESS_MANAGE_OWN = "ADDRESS_MANAGE_OWN";
	static final String CUSTOMER_READ_ALL = "CUSTOMER_READ_ALL";

	private final CurrentActor currentActor;

	CustomerActorAuthorization(CurrentActor currentActor) {
		this.currentActor = currentActor;
	}

	CurrentActorView require(String authority) {
		CurrentActorView actor = currentActor.find().orElseThrow(UnauthenticatedCustomerException::new);
		if (!actor.hasAuthority(authority)) {
			throw new CustomerAccessDeniedException();
		}
		return actor;
	}
}
