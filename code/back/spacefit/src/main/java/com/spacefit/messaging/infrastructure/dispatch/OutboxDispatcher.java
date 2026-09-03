package com.spacefit.messaging.infrastructure.dispatch;

import com.spacefit.messaging.infrastructure.transport.MessageTransport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
class OutboxDispatcher {

	private static final Logger LOGGER = LoggerFactory.getLogger(OutboxDispatcher.class);

	private final OutboxStateService outbox;
	private final MessageTransport transport;

	OutboxDispatcher(OutboxStateService outbox, MessageTransport transport) {
		this.outbox = outbox;
		this.transport = transport;
	}

	@Scheduled(fixedDelayString = "${spacefit.messaging.dispatch-interval:1s}")
	public void dispatch() {
		outbox.pendingBatch().forEach(envelope -> {
			try {
				transport.send(envelope);
				outbox.markPublished(envelope.eventId());
			} catch (RuntimeException failure) {
				outbox.markFailed(envelope.eventId(), failure);
				LOGGER.warn("Message delivery failed: eventId={}, eventType={}, failure={}",
						envelope.eventId(), envelope.eventType(), failure.getClass().getSimpleName());
			}
		});
	}
}
