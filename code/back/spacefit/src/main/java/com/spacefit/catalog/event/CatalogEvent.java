package com.spacefit.catalog.event;

import java.time.Instant;
import java.util.UUID;

/** Metadata shared by every versioned event owned by Catalog. */
public interface CatalogEvent {
	UUID eventId();
	String eventType();
	Instant occurredAt();
	UUID correlationId();
	UUID aggregateId();
	int version();
	Object payload();
}
