package com.spacefit.catalog.application.model;

import java.util.List;
import java.util.UUID;

public record ReservationCommand(String referenceType, UUID referenceId,
		List<StockItemInput> items, UUID actorId) {

	public ReservationCommand {
		items = items == null ? null : List.copyOf(items);
	}
}
