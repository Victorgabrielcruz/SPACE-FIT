package com.spacefit.messaging;

/** Application handler shared by local and AWS transports. */
public interface MessageHandler {

	String consumerName();

	boolean supports(String eventType, int version);

	void handle(EventEnvelope envelope);
}
