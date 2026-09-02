package com.spacefit.customer.event;

import java.time.Instant;
import java.util.UUID;

/** Metadata shared by versioned events owned by the Customer module. */
public interface CustomerEvent {

	UUID eventId();

	String eventType();

	Instant occurredAt();

	UUID correlationId();

	UUID aggregateId();

	int version();
}
