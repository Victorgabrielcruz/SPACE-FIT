package com.spacefit.payment.application.port;

import com.spacefit.payment.PixInstructionsView;

import java.util.Optional;
import java.util.UUID;

/** Persists only displayable Pix instructions, never a raw Mercado Pago response. */
public interface PixInstructionStore {
	void save(PixInstructionsView instructions);
	Optional<PixInstructionsView> findByAttemptId(UUID attemptId);
}
