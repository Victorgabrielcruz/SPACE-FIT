package com.spacefit.messaging.infrastructure.dispatch;

import tools.jackson.databind.ObjectMapper;
import com.spacefit.messaging.EventEnvelope;
import com.spacefit.messaging.MessagingProperties;
import com.spacefit.messaging.infrastructure.persistence.OutboundMessageEntity;
import com.spacefit.messaging.infrastructure.persistence.OutboundMessageRepository;
import com.spacefit.messaging.infrastructure.persistence.OutboundMessageStatus;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

@Service
class OutboxStateService {

	private final OutboundMessageRepository messages;
	private final ObjectMapper mapper;
	private final MessagingProperties properties;
	private final Clock clock;

	OutboxStateService(OutboundMessageRepository messages, ObjectMapper mapper,
			MessagingProperties properties, Clock clock) {
		this.messages = messages;
		this.mapper = mapper;
		this.properties = properties;
		this.clock = clock;
	}

	@Transactional(readOnly = true)
	public List<EventEnvelope> pendingBatch() {
		return messages.findByStatusInAndNextAttemptAtLessThanEqualOrderByOccurredAtAsc(
				List.of(OutboundMessageStatus.PENDING, OutboundMessageStatus.FAILED), clock.instant(),
				PageRequest.of(0, properties.getBatchSize()))
				.stream().map(message -> message.envelope(mapper)).toList();
	}

	@Transactional
	public void markPublished(UUID eventId) {
		messages.findById(eventId).ifPresent(message -> message.published(clock.instant()));
	}

	@Transactional
	public void markFailed(UUID eventId, Throwable failure) {
		messages.findById(eventId).ifPresent(message ->
				message.failed(clock.instant(), properties.getRetryDelay(), failure));
	}
}
