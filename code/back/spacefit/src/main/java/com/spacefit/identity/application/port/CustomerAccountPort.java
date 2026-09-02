package com.spacefit.identity.application.port;

import java.util.Optional;
import java.util.UUID;

public interface CustomerAccountPort {

	UUID createForUser(UUID userId, String fullName, String phone, UUID correlationId);

	Optional<UUID> findCustomerIdByUserId(UUID userId);
}
