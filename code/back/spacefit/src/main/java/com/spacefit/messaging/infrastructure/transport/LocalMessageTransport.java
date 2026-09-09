package com.spacefit.messaging.infrastructure.transport;

import com.spacefit.messaging.EventEnvelope;
import com.spacefit.messaging.infrastructure.consumer.InboundMessageProcessor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "spacefit.messaging.transport", havingValue = "local", matchIfMissing = true)
class LocalMessageTransport implements MessageTransport {

	private final InboundMessageProcessor processor;

	LocalMessageTransport(InboundMessageProcessor processor) {
		this.processor = processor;
	}

	@Override
	public void send(EventEnvelope envelope) {
		// External events (for example StockChanged) may have no local consumer yet.
		// They are still persisted in the outbox and must not be retried forever by
		// the in-process transport. Direct inbound processing remains strict.
		if (processor.supports(envelope)) {
			processor.process(envelope);
		}
	}
}
