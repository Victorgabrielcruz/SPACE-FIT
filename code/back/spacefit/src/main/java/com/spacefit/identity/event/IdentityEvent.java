package com.spacefit.identity.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Metadata required for every event owned by Identity.
 *
 * <p>Concrete events are intentionally added only together with a real consumer.
 * Their payload must be minimal and must never expose credentials or session data.</p>
 */
public interface IdentityEvent {

	UUID eventId();

	String eventType();

	Instant occurredAt();

	UUID correlationId();

	UUID aggregateId();

	int version();
}
