package com.spacefit.messaging.infrastructure.consumer;

import com.spacefit.messaging.EventEnvelope;
import com.spacefit.messaging.MessageHandler;
import com.spacefit.messaging.infrastructure.persistence.ProcessedMessageEntity;
import com.spacefit.messaging.infrastructure.persistence.ProcessedMessageId;
import com.spacefit.messaging.infrastructure.persistence.ProcessedMessageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

@Service
class MessageHandlerInvoker {

	private final ProcessedMessageRepository processed;
	private final Clock clock;

	MessageHandlerInvoker(ProcessedMessageRepository processed, Clock clock) {
		this.processed = processed;
		this.clock = clock;
	}

	@Transactional
	public void invoke(MessageHandler handler, EventEnvelope envelope) {
		String consumerName = handler.consumerName();
		if (consumerName == null || consumerName.isBlank() || consumerName.length() > 120) {
			throw new IllegalStateException("Message handler consumer name is invalid");
		}
		ProcessedMessageId id = new ProcessedMessageId(consumerName, envelope.eventId());
		if (processed.existsById(id)) {
			return;
		}
		handler.handle(envelope);
		processed.saveAndFlush(new ProcessedMessageEntity(id, envelope.eventType(), clock.instant()));
	}
}
