package com.spacefit.payment;

import java.util.Arrays;
import java.util.UUID;

/** Trusted Order command. Provider input is an ephemeral byte buffer and is never part of an event. */
public record QueuePaymentAttemptCommand(UUID paymentId, UUID referenceId, UUID clientRequestId,
		PaymentAttemptMethod method, byte[] providerInstruction, UUID correlationId) {
	public QueuePaymentAttemptCommand {
		providerInstruction = providerInstruction == null ? null : providerInstruction.clone();
	}

	@Override
	public byte[] providerInstruction() {
		return providerInstruction == null ? null : providerInstruction.clone();
	}

	/** Erases the command-owned copy after the attempt has been queued or rejected. */
	public void eraseProviderInstruction() {
		if (providerInstruction != null) Arrays.fill(providerInstruction, (byte) 0);
	}

	@Override
	public String toString() {
		return "QueuePaymentAttemptCommand[paymentId=" + paymentId + ", referenceId=" + referenceId
				+ ", clientRequestId=" + clientRequestId + ", method=" + method
				+ ", providerInstruction=<redacted>, correlationId=" + correlationId + "]";
	}
}
