package com.spacefit.messaging.infrastructure.consumer;

public class UnsupportedMessageException extends RuntimeException {

	public UnsupportedMessageException(String eventType, int version) {
		super("No handler for message type " + eventType + " version " + version);
	}
}
