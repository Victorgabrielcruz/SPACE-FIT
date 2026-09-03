package com.spacefit.messaging.infrastructure.consumer;

import com.spacefit.messaging.EventEnvelope;
import com.spacefit.messaging.MessageHandler;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class InboundMessageProcessor {

	private final List<MessageHandler> handlers;
	private final MessageHandlerInvoker invoker;

	InboundMessageProcessor(List<MessageHandler> handlers, MessageHandlerInvoker invoker) {
		this.handlers = List.copyOf(handlers);
		this.invoker = invoker;
	}

	public void process(EventEnvelope envelope) {
		List<MessageHandler> matching = handlers.stream()
				.filter(handler -> handler.supports(envelope.eventType(), envelope.version()))
				.toList();
		if (matching.isEmpty()) {
			throw new UnsupportedMessageException(envelope.eventType(), envelope.version());
		}
		matching.forEach(handler -> invoker.invoke(handler, envelope));
	}
}
