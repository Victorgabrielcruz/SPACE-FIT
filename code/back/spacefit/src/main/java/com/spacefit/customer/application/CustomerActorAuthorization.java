package com.spacefit.customer.application;

import com.spacefit.shared.CurrentActor;
import com.spacefit.shared.CurrentActorView;
import org.springframework.stereotype.Component;

@Component
final class CustomerActorAuthorization {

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
