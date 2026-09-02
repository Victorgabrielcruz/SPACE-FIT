package com.spacefit.identity.api.common;

import com.spacefit.identity.application.UnauthenticatedException;
import com.spacefit.identity.application.model.AuthenticatedIdentity;
import com.spacefit.identity.domain.authorization.Actor;
import com.spacefit.identity.domain.authorization.ActorType;

public final class AuthenticatedActorFactory {

	private AuthenticatedActorFactory() {
	}

	public static Actor from(AuthenticatedIdentity identity) {
		if (identity == null) {
			throw new UnauthenticatedException();
		}
		return new Actor(identity.userId(), ActorType.USER, identity.permissions());
	}
}
