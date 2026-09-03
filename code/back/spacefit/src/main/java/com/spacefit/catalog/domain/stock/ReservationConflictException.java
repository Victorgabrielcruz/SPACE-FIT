package com.spacefit.catalog.domain.stock;

import com.spacefit.catalog.domain.CatalogConflictException;

public final class ReservationConflictException extends CatalogConflictException {

	public ReservationConflictException(String message) {
		super(message);
	}
}
