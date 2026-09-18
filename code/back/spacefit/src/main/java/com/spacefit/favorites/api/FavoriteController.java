package com.spacefit.favorites.api;

import com.spacefit.favorites.application.FavoriteApplicationService;
import com.spacefit.favorites.application.FavoritePermissions;
import com.spacefit.favorites.application.UnauthenticatedFavoriteException;
import com.spacefit.shared.CurrentCustomer;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** API REST dos favoritos pertencentes ao Customer da sessão. */
@Validated
@RestController
@RequestMapping("/api/v1/customers/me/favorites")
public class FavoriteController {
	private final FavoriteApplicationService favorites;
	private final CurrentCustomer currentCustomer;

	public FavoriteController(FavoriteApplicationService favorites, CurrentCustomer currentCustomer) {
		this.favorites = favorites;
		this.currentCustomer = currentCustomer;
	}

	@GetMapping
	@PreAuthorize(FavoritePermissions.HAS_FAVORITE_MANAGE_OWN)
	public ResponseEntity<FavoriteListResponse> list(
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(50) int size) {
		return ok(FavoriteListResponse.from(favorites.list(customerId(), page, size)));
	}

	@GetMapping("/status")
	@PreAuthorize(FavoritePermissions.HAS_FAVORITE_MANAGE_OWN)
	public ResponseEntity<FavoriteStatusResponse> status(
			@RequestParam(required = false) List<UUID> productIds) {
		return ok(new FavoriteStatusResponse(favorites.status(customerId(), productIds)));
	}

	@PutMapping("/{productId}")
	@PreAuthorize(FavoritePermissions.HAS_FAVORITE_MANAGE_OWN)
	public ResponseEntity<FavoriteResponse> add(@PathVariable UUID productId) {
		return ok(FavoriteResponse.from(favorites.add(customerId(), productId)));
	}

	@DeleteMapping("/{productId}")
	@PreAuthorize(FavoritePermissions.HAS_FAVORITE_MANAGE_OWN)
	public ResponseEntity<Void> remove(@PathVariable UUID productId) {
		favorites.remove(customerId(), productId);
		return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
	}

	private UUID customerId() {
		return currentCustomer.findCustomerId().orElseThrow(UnauthenticatedFavoriteException::new);
	}

	private static <T> ResponseEntity<T> ok(T body) {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(body);
	}
}
