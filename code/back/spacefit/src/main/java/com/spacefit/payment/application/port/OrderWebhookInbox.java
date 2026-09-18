package com.spacefit.payment.application.port;

/** Durable pointer to an authenticated provider order notification. */
public interface OrderWebhookInbox extends OrderWebhookReceiver {
	java.util.List<Claim> claim(int limit);
	void complete(Claim claim);
	void retry(Claim claim, int delaySeconds);

	record Claim(String requestId, String externalOrderId, int attempts) { }
}
