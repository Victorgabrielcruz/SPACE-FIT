package com.spacefit.payment;

import java.util.UUID;

/** Commands available to trusted modules; this is not a customer-facing controller. */
public interface PaymentApi {

	/** Creates or returns the pending payment for one immutable business reference. The provider is server-selected. */
	PaymentView createPending(CreatePendingPaymentCommand command);

	/** Cancels an unprocessed payment after checking that its reference matches. */
	PaymentView cancelPending(UUID paymentId, UUID referenceId);
}
