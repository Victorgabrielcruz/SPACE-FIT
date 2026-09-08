package com.spacefit.catalog.application.port;

import com.spacefit.catalog.application.model.InventoryItemView;
import com.spacefit.catalog.application.model.InventorySearchCriteria;
import com.spacefit.catalog.application.model.InventorySummaryView;
import com.spacefit.catalog.application.model.PageRequest;
import com.spacefit.catalog.application.model.PageResult;

import java.util.Optional;
import java.util.UUID;

public interface InventoryQueryRepository {
	PageResult<InventoryItemView> search(InventorySearchCriteria criteria, PageRequest pageRequest);
	Optional<InventoryItemView> findByVariantId(UUID variantId);
	InventorySummaryView summary();
}
