package com.spacefit.payment.application.port;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Short-lived provider input, kept outside Payment and PaymentAttempt. Callers erase plaintext buffers after use. */
public interface AttemptInstructionStore {
	/** Requires the attempt to have been persisted in the caller's transaction. An identical replay keeps the original expiry. */
	void store(UUID attemptId, byte[] instruction, Instant expiresAt);

	/** Returns no instruction after expiry, deleting the expired row. The caller deletes a consumed instruction. */
	Optional<byte[]> read(UUID attemptId);

	void delete(UUID attemptId);

	int deleteExpired();
}
