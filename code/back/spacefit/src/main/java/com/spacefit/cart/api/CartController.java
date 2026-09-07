package com.spacefit.cart.api;

import com.spacefit.cart.application.CartApplicationService;
import com.spacefit.cart.application.CartPermissions;
import com.spacefit.cart.application.UnauthenticatedCartException;
import com.spacefit.shared.CurrentCustomer;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/cart")
public class CartController {

	private final CartApplicationService carts;
	private final CurrentCustomer currentCustomer;

	public CartController(CartApplicationService carts, CurrentCustomer currentCustomer) {
		this.carts = carts;
		this.currentCustomer = currentCustomer;
	}

	@GetMapping
	@PreAuthorize(CartPermissions.HAS_CART_MANAGE_OWN)
	public ResponseEntity<CartResponse> get() {
		return response(carts.getCart(customerId()));
	}

	@PostMapping("/items")
	@PreAuthorize(CartPermissions.HAS_CART_MANAGE_OWN)
	public ResponseEntity<CartResponse> add(@Valid @RequestBody AddCartItemRequest request) {
		return response(carts.addItem(customerId(), request.productVariantId(), request.quantity()));
	}

	@PatchMapping("/items/{itemId}")
	@PreAuthorize(CartPermissions.HAS_CART_MANAGE_OWN)
	public ResponseEntity<CartResponse> update(@PathVariable UUID itemId,
			@Valid @RequestBody UpdateCartItemRequest request) {
		return response(carts.changeItemQuantity(customerId(), itemId, request.quantity()));
	}

	@DeleteMapping("/items/{itemId}")
	@PreAuthorize(CartPermissions.HAS_CART_MANAGE_OWN)
	public ResponseEntity<Void> remove(@PathVariable UUID itemId) {
		carts.removeItem(customerId(), itemId);
		return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
	}

	@DeleteMapping
	@PreAuthorize(CartPermissions.HAS_CART_MANAGE_OWN)
	public ResponseEntity<Void> clear() {
		carts.clear(customerId());
		return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
	}

	private UUID customerId() {
		return currentCustomer.findCustomerId().orElseThrow(UnauthenticatedCartException::new);
	}

	private static ResponseEntity<CartResponse> response(
			com.spacefit.cart.application.model.CartView view) {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(CartResponse.from(view));
	}
}
