package com.spacefit.shared;

import java.util.Optional;
import java.util.UUID;

/** Safe access to the customer associated with the current authenticated session. */
public interface CurrentCustomer {

	Optional<UUID> findCustomerId();
}
