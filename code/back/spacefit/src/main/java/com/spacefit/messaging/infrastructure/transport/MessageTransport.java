package com.spacefit.messaging.infrastructure.transport;

import com.spacefit.messaging.EventEnvelope;

public interface MessageTransport {

	void send(EventEnvelope envelope);
}
