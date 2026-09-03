package com.spacefit.catalog.application.port;

import com.spacefit.catalog.domain.stock.Stock;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StockRepository {

	Optional<Stock> findByVariantId(UUID variantId);

	Optional<Stock> findByVariantIdForUpdate(UUID variantId);

	List<Stock> findByVariantIds(Collection<UUID> variantIds);

	List<Stock> findByVariantIdsForUpdate(List<UUID> orderedVariantIds);

	List<Stock> findLowStock();

	Stock save(Stock stock);

	List<Stock> saveAll(Collection<Stock> stocks);
}
