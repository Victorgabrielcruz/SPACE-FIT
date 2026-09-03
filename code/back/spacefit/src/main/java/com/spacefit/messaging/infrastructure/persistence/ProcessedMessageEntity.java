package com.spacefit.messaging.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "processed_message", schema = "messaging")
public class ProcessedMessageEntity {

	@EmbeddedId
	private ProcessedMessageId id;

	@Column(name = "event_type", nullable = false, length = 120)
	private String eventType;

	@Column(name = "processed_at", nullable = false)
	private Instant processedAt;

	protected ProcessedMessageEntity() {
	}

	public ProcessedMessageEntity(ProcessedMessageId id, String eventType, Instant processedAt) {
		this.id = id;
		this.eventType = eventType;
		this.processedAt = processedAt;
	}
}
