package com.spacefit.payment;

import java.util.UUID;

/** Commands available to trusted modules; this is not a customer-facing controller. */
public interface PaymentApi {

	/** Creates once or returns the existing Payment for a business reference, including a terminal replay. */
	PaymentView createPending(CreatePendingPaymentCommand command);

	/** Creates one queued attempt per client request and writes its processing command to the Outbox. */
	PaymentAttemptAcceptedView queueAttempt(QueuePaymentAttemptCommand command);

	/** Processes a CounterSale synchronously with Fake and replays by sale reference. */
	PaymentView createAndProcessCounterSale(CreateCounterSalePaymentCommand command);

	/** Cancels a pending payment after checking its reference and any outstanding attempt. */
	PaymentView cancelPending(UUID paymentId, UUID referenceId);

	/** Passes the caller's correlation id through to the cancellation event. */
	PaymentView cancelPending(UUID paymentId, UUID referenceId, UUID correlationId);
}
