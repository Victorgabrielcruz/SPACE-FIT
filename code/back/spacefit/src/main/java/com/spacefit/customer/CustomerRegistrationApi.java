package com.spacefit.customer;

import java.util.Optional;
import java.util.UUID;

/** Public module boundary used by Identity during customer registration. */
public interface CustomerRegistrationApi {

	CustomerRegistrationResult register(CustomerRegistrationCommand command);

	Optional<UUID> findCustomerIdByUserId(UUID userId);
}
