package com.spacefit.messaging.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

@Embeddable
public class ProcessedMessageId implements Serializable {

	@Column(name = "consumer_name", nullable = false, length = 120)
	private String consumerName;

	@Column(name = "event_id", nullable = false)
	private UUID eventId;

	protected ProcessedMessageId() {
	}

	public ProcessedMessageId(String consumerName, UUID eventId) {
		this.consumerName = consumerName;
		this.eventId = eventId;
	}

	@Override
	public boolean equals(Object other) {
		return this == other || other instanceof ProcessedMessageId that
				&& Objects.equals(consumerName, that.consumerName) && Objects.equals(eventId, that.eventId);
	}

	@Override
	public int hashCode() {
		return Objects.hash(consumerName, eventId);
	}
}
