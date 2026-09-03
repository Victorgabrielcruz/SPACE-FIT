package com.spacefit.catalog.application.port;

import com.spacefit.catalog.domain.stock.StockReference;
import com.spacefit.catalog.domain.stock.StockReservation;

import java.util.Optional;
import java.util.UUID;

public interface StockReservationRepository {

	Optional<StockReservation> findByIdForUpdate(UUID id);

	Optional<StockReservation> findByReference(StockReference reference);

	Optional<StockReservation> findByReferenceForUpdate(StockReference reference);

	StockReservation save(StockReservation reservation);
}
