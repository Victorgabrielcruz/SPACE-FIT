package com.spacefit.messaging;

import java.util.UUID;

/** Persists a business message in the transactional outbox. */
public interface BusinessMessagePublisher {

	UUID publish(String eventType, int version, UUID correlationId, UUID aggregateId, Object payload);
}
