package com.spacefit.identity.application.port;

import com.spacefit.identity.application.model.AuthSessionView;
import com.spacefit.identity.domain.user.User;

import java.util.Optional;
import java.util.UUID;

public interface SessionPort {

	AuthSessionView establishOrRotate(User user, UUID customerId);

	void invalidateAllForPrincipal(String principalName);

	Optional<AuthSessionView> current();

	void invalidate();
}
