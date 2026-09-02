package com.spacefit.customer;

import java.util.Optional;
import java.util.UUID;

/** Public read boundary used by modules such as Order without exposing Customer entities. */
public interface CustomerQueryApi {

	Optional<CustomerSummary> findByUserId(UUID userId);

	CustomerCheckoutView getForCheckout(UUID customerId);

	AddressSnapshot getAddressForCheckout(UUID customerId, UUID addressId);
}
