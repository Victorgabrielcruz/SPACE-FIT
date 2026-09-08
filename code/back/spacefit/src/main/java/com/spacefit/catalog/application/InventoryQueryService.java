package com.spacefit.catalog.application;

import com.spacefit.catalog.application.model.InventoryItemView;
import com.spacefit.catalog.application.model.InventorySearchCriteria;
import com.spacefit.catalog.application.model.InventorySummaryView;
import com.spacefit.catalog.application.model.PageRequest;
import com.spacefit.catalog.application.model.PageResult;
import com.spacefit.catalog.application.port.InventoryQueryRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

public class InventoryQueryService {
	private final InventoryQueryRepository inventory;

	public InventoryQueryService(InventoryQueryRepository inventory) {
		this.inventory = inventory;
	}

	@Transactional(readOnly = true)
	@PreAuthorize(CatalogPermissions.HAS_STOCK_READ)
	public PageResult<InventoryItemView> search(InventorySearchCriteria criteria, PageRequest pageRequest) {
		return inventory.search(criteria, pageRequest);
	}

	@Transactional(readOnly = true)
	@PreAuthorize(CatalogPermissions.HAS_STOCK_READ)
	public InventoryItemView get(UUID variantId) {
		return inventory.findByVariantId(variantId)
				.orElseThrow(() -> new CatalogResourceNotFoundException("Inventory variant", variantId));
	}

	@Transactional(readOnly = true)
	@PreAuthorize(CatalogPermissions.HAS_STOCK_READ)
	public InventorySummaryView summary() {
		return inventory.summary();
	}
}
