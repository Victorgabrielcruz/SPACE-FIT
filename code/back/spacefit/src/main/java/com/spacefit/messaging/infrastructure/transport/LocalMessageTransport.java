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
		processor.process(envelope);
	}
}
