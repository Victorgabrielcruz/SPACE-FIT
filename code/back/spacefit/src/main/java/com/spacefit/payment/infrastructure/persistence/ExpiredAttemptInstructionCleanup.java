package com.spacefit.payment.infrastructure.persistence;

import com.spacefit.payment.application.port.AttemptInstructionStore;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Best-effort cleanup; reads also delete expired instructions before returning plaintext. */
@Component
class ExpiredAttemptInstructionCleanup {
	private final AttemptInstructionStore instructions;

	ExpiredAttemptInstructionCleanup(AttemptInstructionStore instructions) {
		this.instructions = instructions;
	}

	@Scheduled(fixedDelayString = "${spacefit.payment.instruction.cleanup-interval:1m}",
			initialDelayString = "${spacefit.payment.instruction.cleanup-interval:1m}")
	void deleteExpired() {
		instructions.deleteExpired();
	}
}
