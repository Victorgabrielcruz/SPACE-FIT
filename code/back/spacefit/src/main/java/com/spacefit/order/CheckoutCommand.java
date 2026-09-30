package com.spacefit.order;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Trusted checkout input; prices, quantities and provider choice come from server-side boundaries. */
public record CheckoutCommand(UUID requestId, UUID customerId, long cartVersion,
		List<UUID> cartItemIds, FulfillmentType fulfillmentType, UUID addressId,
		UUID actorId, UUID correlationId, boolean deliveryAccepted, String deliveryPolicyVersion) {
	public CheckoutCommand(UUID requestId, UUID customerId, long cartVersion,
			List<UUID> cartItemIds, FulfillmentType fulfillmentType, UUID addressId,
			UUID actorId, UUID correlationId) {
		this(requestId, customerId, cartVersion, cartItemIds, fulfillmentType, addressId,
				actorId, correlationId, false, null);
	}
	public CheckoutCommand {
		Objects.requireNonNull(requestId, "Checkout request id is required");
		Objects.requireNonNull(customerId, "Customer id is required");
		Objects.requireNonNull(cartItemIds, "Cart item ids are required");
		Objects.requireNonNull(fulfillmentType, "Fulfillment type is required");
		Objects.requireNonNull(actorId, "Actor id is required");
		Objects.requireNonNull(correlationId, "Correlation id is required");
		cartItemIds = List.copyOf(cartItemIds);
		if (cartVersion < 0 || cartItemIds.isEmpty() || cartItemIds.stream().anyMatch(Objects::isNull)
				|| cartItemIds.stream().distinct().count() != cartItemIds.size()) {
			throw new IllegalArgumentException("Checkout selection is invalid");
		}
		if (fulfillmentType == FulfillmentType.DELIVERY && addressId == null
				|| fulfillmentType == FulfillmentType.PICKUP && addressId != null) {
			throw new IllegalArgumentException("Checkout address does not match fulfillment type");
		}
	}
}
