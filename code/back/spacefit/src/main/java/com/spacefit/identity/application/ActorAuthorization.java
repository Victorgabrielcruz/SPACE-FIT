package com.spacefit.identity.application;

import com.spacefit.identity.domain.authorization.Actor;
import com.spacefit.identity.domain.authorization.PermissionCode;

final class ActorAuthorization {

	private ActorAuthorization() {
	}

	static void require(Actor actor, PermissionCode permission) {
		if (actor == null || !actor.hasPermission(permission)) {
			throw new ApplicationAccessDeniedException(permission);
		}
	}
}
