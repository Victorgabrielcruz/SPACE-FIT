package com.spacefit.messaging;

import java.time.Instant;
import java.util.UUID;

/** Persists a business message in the transactional outbox. */
public interface BusinessMessagePublisher {

	UUID publish(String eventType, int version, UUID correlationId, UUID aggregateId, Object payload);

	/** Persists an envelope whose business metadata was assigned by the owning module. */
	UUID publish(UUID eventId, String eventType, int version, Instant occurredAt,
			UUID correlationId, UUID aggregateId, Object payload);
}
