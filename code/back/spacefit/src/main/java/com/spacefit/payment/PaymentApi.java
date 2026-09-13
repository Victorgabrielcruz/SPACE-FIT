package com.spacefit.payment;

import java.util.UUID;

/** Commands available to trusted modules; this is not a customer-facing controller. */
public interface PaymentApi {

	/** Creates once or returns the existing Payment for a business reference, including a terminal replay. */
	PaymentView createPending(CreatePendingPaymentCommand command);

	/** Cancels an unprocessed payment after checking that its reference matches. */
	PaymentView cancelPending(UUID paymentId, UUID referenceId);
}
