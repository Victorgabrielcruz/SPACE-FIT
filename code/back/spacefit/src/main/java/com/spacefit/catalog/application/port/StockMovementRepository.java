package com.spacefit.catalog.application.port;

import com.spacefit.catalog.application.model.MovementSearchCriteria;
import com.spacefit.catalog.application.model.PageRequest;
import com.spacefit.catalog.application.model.PageResult;
import com.spacefit.catalog.domain.stock.StockMovement;
import com.spacefit.catalog.domain.stock.StockReference;

import java.util.Collection;
import java.util.List;

public interface StockMovementRepository {

	StockMovement save(StockMovement movement);

	List<StockMovement> saveAll(Collection<StockMovement> movements);

	List<StockMovement> findByReference(StockReference reference);

	PageResult<StockMovement> search(MovementSearchCriteria criteria, PageRequest pageRequest);
}
