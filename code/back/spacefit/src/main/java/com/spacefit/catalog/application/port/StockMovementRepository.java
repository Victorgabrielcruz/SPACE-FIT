package com.spacefit.catalog.application.port;

import com.spacefit.catalog.application.model.MovementSearchCriteria;
import com.spacefit.catalog.application.model.PageRequest;
import com.spacefit.catalog.application.model.PageResult;
import com.spacefit.catalog.domain.stock.StockMovement;
import com.spacefit.catalog.domain.stock.StockReference;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StockMovementRepository {
	Optional<StockMovement> findById(UUID id);

	StockMovement save(StockMovement movement);

	List<StockMovement> saveAll(Collection<StockMovement> movements);

	List<StockMovement> findByReference(StockReference reference);

	PageResult<StockMovement> search(MovementSearchCriteria criteria, PageRequest pageRequest);
}
