package com.spacefit.messaging.infrastructure.persistence;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import com.spacefit.messaging.EventEnvelope;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "outbound_message", schema = "messaging")
public class OutboundMessageEntity {

	@Id
	@Column(name = "event_id", nullable = false)
	private UUID eventId;

	@Column(name = "event_type", nullable = false, length = 120)
	private String eventType;

	@Column(name = "event_version", nullable = false)
	private int eventVersion;

	@Column(name = "occurred_at", nullable = false)
	private Instant occurredAt;

	@Column(name = "correlation_id", nullable = false)
	private UUID correlationId;

	@Column(name = "aggregate_id", nullable = false)
	private UUID aggregateId;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "payload", nullable = false, columnDefinition = "jsonb")
	private String payload;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 20)
	private OutboundMessageStatus status;

	@Column(name = "attempts", nullable = false)
	private int attempts;

	@Column(name = "next_attempt_at", nullable = false)
	private Instant nextAttemptAt;

	@Column(name = "published_at")
	private Instant publishedAt;

	@Column(name = "last_error", length = 255)
	private String lastError;

	protected OutboundMessageEntity() {
	}

	OutboundMessageEntity(EventEnvelope envelope, String payload) {
		this.eventId = envelope.eventId();
		this.eventType = envelope.eventType();
		this.eventVersion = envelope.version();
		this.occurredAt = envelope.occurredAt();
		this.correlationId = envelope.correlationId();
		this.aggregateId = envelope.aggregateId();
		this.payload = payload;
		this.status = OutboundMessageStatus.PENDING;
		this.attempts = 0;
		this.nextAttemptAt = envelope.occurredAt();
	}

	public EventEnvelope envelope(ObjectMapper mapper) {
		try {
			return new EventEnvelope(eventId, eventType, eventVersion, occurredAt, correlationId,
					aggregateId, mapper.readTree(payload));
		} catch (JacksonException exception) {
			throw new IllegalStateException("Persisted message payload is invalid", exception);
		}
	}

	public void published(Instant now) {
		status = OutboundMessageStatus.PUBLISHED;
		publishedAt = now;
		lastError = null;
	}

	public void failed(Instant now, Duration retryDelay, Throwable failure) {
		status = OutboundMessageStatus.FAILED;
		attempts++;
		nextAttemptAt = now.plus(retryDelay.multipliedBy(Math.min(attempts, 12)));
		lastError = failure.getClass().getSimpleName();
	}

	UUID eventId() { return eventId; }
}
