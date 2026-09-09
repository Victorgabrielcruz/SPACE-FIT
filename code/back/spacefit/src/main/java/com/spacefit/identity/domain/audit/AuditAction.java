package com.spacefit.identity.domain.audit;

import java.util.Set;

public enum AuditAction {
	STOCK_ADJUSTED(Set.of("reason", "previousQuantity", "newQuantity", "productVariantId")),
	PRODUCT_PRICE_CHANGED(Set.of("previousPrice", "newPrice", "productId")),
	PRODUCT_DEACTIVATED(Set.of("reason", "productId")),
	PRODUCT_DELETED(Set.of("productName")),
	PRODUCT_VARIANT_DELETED(Set.of("productId")),
	ORDER_CANCELLED(Set.of("reasonCode", "note", "previousStatus")),
	ORDER_PICKUP_COMPLETED(Set.of("orderNumber", "manualCompletion")),
	ORDER_MANUALLY_COMPLETED(Set.of("reason", "orderNumber")),
	USER_ROLE_CHANGED(Set.of("previousRoles", "newRoles", "targetUserId")),
	USER_PERMISSION_CHANGED(Set.of("roleCode", "previousPermissions", "newPermissions")),
	USER_STATUS_CHANGED(Set.of("previousStatus", "newStatus", "targetUserId")),
	OWNER_BOOTSTRAPPED(Set.of("ownerUserId")),
	COUNTER_SALE_COMPLETED(Set.of("saleNumber")),
	REPORT_SUMMARIES_REBUILT(Set.of("from", "to", "projection")),
	STOREFRONT_HOME_UPDATED(Set.of("sectionCount")),
	STOREFRONT_FEATURED_CATEGORIES_UPDATED(Set.of("categoryCount")),
	STOREFRONT_HERO_PUBLISHED(Set.of("status")),
	STOREFRONT_HERO_ARCHIVED(Set.of("status")),
	STOREFRONT_MUSA_FIT_PUBLISHED(Set.of("status")),
	STOREFRONT_MUSA_FIT_ARCHIVED(Set.of("status")),
	STOREFRONT_MUSA_FIT_REORDERED(Set.of("itemCount")),
	STOREFRONT_MEDIA_UPLOADED(Set.of("contentType", "sizeBytes", "width", "height")),
	STOREFRONT_MEDIA_REMOVED(Set.of());

	private final Set<String> allowedMetadataKeys;

	AuditAction(Set<String> allowedMetadataKeys) {
		this.allowedMetadataKeys = Set.copyOf(allowedMetadataKeys);
	}

	public Set<String> allowedMetadataKeys() {
		return allowedMetadataKeys;
	}
}
