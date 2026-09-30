package com.spacefit.order.application.port;

import com.spacefit.customer.AddressSnapshot;
import com.spacefit.order.CheckoutOrderView;
import com.spacefit.order.DeliveryAcceptanceView;
import com.spacefit.order.FulfillmentType;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CheckoutOrderStore {
	void lockRequest(UUID requestId);
	Optional<StoredCheckout> findByRequest(UUID customerId, UUID requestId);
	Optional<CheckoutOrderView> findOwned(UUID orderId, UUID customerId);
	String nextOrderNumber();
	void save(NewCheckout checkout);

	record Item(UUID cartItemId, UUID variantId, UUID productId, String productName,
			String sku, long quantity, BigDecimal unitPrice, BigDecimal unitCost) { }
	record NewCheckout(UUID orderId, UUID requestId, String requestFingerprint,
			UUID customerId, UUID cartId, long cartVersion, UUID paymentId, UUID reservationId,
			String orderNumber, FulfillmentType fulfillmentType, AddressSnapshot address,
			BigDecimal subtotal, BigDecimal deliveryFee, BigDecimal total, List<Item> items,
			DeliveryAcceptanceView deliveryAcceptance, UUID actorId,
			UUID correlationId) { }
	record StoredCheckout(CheckoutOrderView view, String requestFingerprint) { }
}
