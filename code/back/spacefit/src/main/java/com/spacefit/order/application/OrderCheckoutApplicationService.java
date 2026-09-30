package com.spacefit.order.application;

import com.spacefit.cart.CartCheckoutApi;
import com.spacefit.cart.CartSnapshot;
import com.spacefit.catalog.CatalogInventoryApi;
import com.spacefit.catalog.CatalogItemRequest;
import com.spacefit.catalog.CatalogOrderQuote;
import com.spacefit.customer.AddressSnapshot;
import com.spacefit.customer.CustomerQueryApi;
import com.spacefit.order.CheckoutCommand;
import com.spacefit.order.CheckoutOrderView;
import com.spacefit.order.DeliveryAcceptanceView;
import com.spacefit.order.DeliveryPolicy;
import com.spacefit.order.FulfillmentType;
import com.spacefit.order.OrderCheckoutApi;
import com.spacefit.order.application.port.CheckoutOrderStore;
import com.spacefit.payment.CreatePendingPaymentCommand;
import com.spacefit.payment.PaymentApi;
import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.PaymentStatus;
import com.spacefit.shared.AuditApi;
import com.spacefit.shared.AuditCommand;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Checkout and Payment creation share one local transaction; provider processing starts later. */
@Service
public class OrderCheckoutApplicationService implements OrderCheckoutApi {
	private final CheckoutOrderStore orders;
	private final CustomerQueryApi customers;
	private final CartCheckoutApi carts;
	private final CatalogInventoryApi catalog;
	private final PaymentApi payments;
	private final AuditApi audit;
	private final Clock clock;

	public OrderCheckoutApplicationService(CheckoutOrderStore orders, CustomerQueryApi customers,
			CartCheckoutApi carts, CatalogInventoryApi catalog, PaymentApi payments,
			AuditApi audit, Clock clock) {
		this.orders = orders;
		this.customers = customers;
		this.carts = carts;
		this.catalog = catalog;
		this.payments = payments;
		this.audit = audit;
		this.clock = clock;
	}

	@Override
	@Transactional
	public CheckoutOrderView checkout(CheckoutCommand command) {
		Objects.requireNonNull(command, "Checkout command is required");
		String fingerprint = fingerprint(command);
		orders.lockRequest(command.requestId());
		var prior = orders.findByRequest(command.customerId(), command.requestId());
		if (prior.isPresent()) {
			if (!prior.get().requestFingerprint().equals(fingerprint)) {
				throw new IllegalStateException("Checkout request id was reused with different input");
			}
			return prior.get().view();
		}
		DeliveryAcceptanceView acceptance = null;
		if (command.fulfillmentType() == FulfillmentType.DELIVERY) {
			if (!command.deliveryAccepted() || !DeliveryPolicy.VERSION.equals(command.deliveryPolicyVersion())) {
				throw new InvalidDeliveryAcceptanceException();
			}
			var policy = DeliveryPolicy.current();
			acceptance = new DeliveryAcceptanceView(policy.policyId(), policy.version(),
					policy.notice(), policy.provisional(), clock.instant().truncatedTo(ChronoUnit.MICROS));
		} else if (command.deliveryAccepted() || command.deliveryPolicyVersion() != null) {
			throw new InvalidDeliveryAcceptanceException();
		}
		var customer = customers.getForCheckout(command.customerId());
		if (!command.customerId().equals(customer.customerId())) {
			throw new IllegalStateException("Checkout customer does not match request");
		}
		AddressSnapshot address = command.fulfillmentType() == FulfillmentType.DELIVERY
				? customers.getAddressForCheckout(command.customerId(), command.addressId()) : null;
		if (address != null && !address.addressId().equals(command.addressId())) {
			throw new IllegalStateException("Checkout address does not match request");
		}
		CartSnapshot cart = carts.getCheckoutSnapshot(command.customerId(), command.cartItemIds());
		if (!cart.customerId().equals(command.customerId()) || cart.version() != command.cartVersion()
				|| cart.items().size() != command.cartItemIds().size()
				|| !cart.items().stream().map(item -> item.cartItemId()).collect(java.util.stream.Collectors.toSet())
						.equals(new java.util.HashSet<>(command.cartItemIds()))) {
			throw new IllegalStateException("Checkout cart snapshot does not match selection or version");
		}
		List<CatalogItemRequest> items = cart.items().stream()
				.map(item -> new CatalogItemRequest(item.productVariantId(), item.quantity())).toList();
		Map<UUID, CatalogOrderQuote> quotes = quote(items);
		List<CheckoutOrderStore.Item> snapshots = cart.items().stream().map(item -> {
			CatalogOrderQuote quote = quotes.get(item.productVariantId());
			return new CheckoutOrderStore.Item(item.cartItemId(), item.productVariantId(),
					quote.productId(), quote.productName(), quote.sku(), item.quantity(),
					quote.unitPrice(), quote.unitCost());
		}).toList();
		BigDecimal subtotal = snapshots.stream().map(item -> item.unitPrice()
				.multiply(BigDecimal.valueOf(item.quantity())))
				.reduce(BigDecimal.ZERO, BigDecimal::add);
		BigDecimal fee = BigDecimal.ZERO.setScale(2);
		BigDecimal total = subtotal.setScale(2);
		if (total.signum() <= 0) throw new IllegalStateException("Checkout total must be positive");
		UUID orderId = UUID.randomUUID();
		var reservation = catalog.reserve("ORDER", orderId, items, command.actorId(),
				command.correlationId());
		if (reservation == null || !orderId.equals(reservation.referenceId())
				|| !"ORDER".equals(reservation.referenceType())
				|| !"RESERVED".equals(reservation.status()) || reservation.reservationId() == null
				|| reservation.items() == null || reservation.items().size() != items.size()
				|| !new java.util.HashSet<>(reservation.items()).equals(new java.util.HashSet<>(items))) {
			throw new IllegalStateException("Checkout reservation was not confirmed");
		}
		var payment = payments.createPending(new CreatePendingPaymentCommand(PaymentReferenceType.ORDER,
				orderId, total, command.correlationId()));
		if (payment == null || payment.status() != PaymentStatus.PENDING
				|| payment.referenceType() != PaymentReferenceType.ORDER
				|| !orderId.equals(payment.referenceId()) || payment.paymentId() == null
				|| payment.amount().compareTo(total) != 0 || !"BRL".equals(payment.currency())) {
			throw new IllegalStateException("Pending Payment does not match checkout");
		}
		String number = orders.nextOrderNumber();
		orders.save(new CheckoutOrderStore.NewCheckout(orderId, command.requestId(), fingerprint,
				command.customerId(), cart.cartId(), cart.version(), payment.paymentId(),
				reservation.reservationId(), number, command.fulfillmentType(), address,
				subtotal.setScale(2), fee, total, snapshots, acceptance, command.actorId(), command.correlationId()));
		if (acceptance != null) {
			audit.record(new AuditCommand(command.actorId(), "ORDER_DELIVERY_ACCEPTED",
					"ORDER", orderId.toString(), command.correlationId(), Map.of("policyId", acceptance.policyId(),
					"version", acceptance.version(), "acceptedAt", acceptance.acceptedAt().toString())));
		}
		carts.convertSelection(command.customerId(), cart.cartId(), cart.version(), orderId,
				command.cartItemIds());
		return new CheckoutOrderView(orderId, number, command.customerId(), payment.paymentId(),
				reservation.reservationId(), subtotal.setScale(2), fee, total,
				command.fulfillmentType(), "PENDING_PAYMENT", null, null, null, acceptance);
	}

	private Map<UUID, CatalogOrderQuote> quote(List<CatalogItemRequest> items) {
		List<CatalogOrderQuote> response = catalog.quoteForOrder(items);
		if (response == null || response.size() != items.size()) {
			throw new IllegalStateException("Catalog quote is incomplete");
		}
		Map<UUID, Long> requested = new HashMap<>();
		for (CatalogItemRequest item : items) {
			if (requested.putIfAbsent(item.productVariantId(), item.quantity()) != null) {
				throw new IllegalStateException("Duplicate variant in checkout cart");
			}
		}
		Map<UUID, CatalogOrderQuote> result = new HashMap<>();
		for (CatalogOrderQuote quote : response) {
			if (quote == null || quote.productId() == null || quote.productVariantId() == null
					|| quote.productName() == null || quote.productName().isBlank()
					|| quote.sku() == null || quote.sku().isBlank()
					|| quote.unitPrice() == null || quote.unitPrice().signum() < 0
					|| quote.unitPrice().scale() > 2 || quote.unitCost() == null
					|| quote.unitCost().signum() < 0 || quote.unitCost().scale() > 2
					|| !quote.sellable() || quote.availableQuantity() < quote.requestedQuantity()
					|| !Objects.equals(requested.get(quote.productVariantId()), quote.requestedQuantity())
					|| result.putIfAbsent(quote.productVariantId(), quote) != null) {
				throw new IllegalStateException("Catalog quote is invalid or unavailable");
			}
		}
		return result;
	}

	private static String fingerprint(CheckoutCommand command) {
		String raw = command.cartVersion() + ":" + command.fulfillmentType() + ":"
				+ command.addressId() + ":" + command.cartItemIds().stream().sorted()
						.map(UUID::toString).collect(java.util.stream.Collectors.joining(","));
		// Keep old fingerprints valid for existing requests with no acceptance evidence.
		if (command.deliveryAccepted() || command.deliveryPolicyVersion() != null) {
			raw += ":acceptance:" + command.deliveryAccepted() + ":" + command.deliveryPolicyVersion();
		}
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
					.digest(raw.getBytes(StandardCharsets.UTF_8)));
		} catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("SHA-256 is unavailable", exception);
		}
	}
}
