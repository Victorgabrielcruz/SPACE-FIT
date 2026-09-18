package com.spacefit.payment.application.port;

/** Persists a verified order notification before the HTTP acknowledgement. */
public interface OrderWebhookReceiver {
	void receive(String requestId, String externalOrderId, String signatureTimestamp);
}
