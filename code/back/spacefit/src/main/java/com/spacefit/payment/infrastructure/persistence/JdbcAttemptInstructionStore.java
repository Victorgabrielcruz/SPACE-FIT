package com.spacefit.payment.infrastructure.persistence;

import com.spacefit.payment.application.port.AttemptInstructionStore;
import com.spacefit.payment.domain.PaymentTransitionException;
import com.spacefit.payment.domain.PaymentValidationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Optional;
import java.util.UUID;

/** Stores only ciphertext; caller's transaction must persist the attempt before this insert. */
@Repository
class JdbcAttemptInstructionStore implements AttemptInstructionStore {
	private static final int MAX_INSTRUCTION_BYTES = 4096;
	private static final Duration MAX_TTL = Duration.ofMinutes(15);
	private final JdbcTemplate jdbc;
	private final AttemptInstructionCipher cipher;
	private final Clock clock;

	JdbcAttemptInstructionStore(JdbcTemplate jdbc, AttemptInstructionCipher cipher, Clock clock) {
		this.jdbc = jdbc;
		this.cipher = cipher;
		this.clock = clock;
	}

	@Override
	@Transactional(propagation = Propagation.MANDATORY)
	public void store(UUID attemptId, byte[] instruction, Instant expiresAt) {
		if (attemptId == null || instruction == null || instruction.length == 0
				|| instruction.length > MAX_INSTRUCTION_BYTES || expiresAt == null) {
			throw new PaymentValidationException("Attempt instruction or expiry is invalid");
		}
		Instant now = clock.instant();
		if (!expiresAt.isAfter(now) || expiresAt.isAfter(now.plus(MAX_TTL))) {
			throw new PaymentValidationException("Attempt instruction expiry must be within 15 minutes");
		}
		AttemptInstructionCipher.Encrypted encrypted = cipher.encrypt(attemptId, instruction);
		int inserted = jdbc.update("""
				insert into payment.attempt_instruction
					(attempt_id, encrypted_payload, nonce, key_id, created_at, expires_at)
				select a.id, ?, ?, ?, ?, ? from payment.payment_attempt a
				join payment.payment p on p.id = a.payment_id
				where a.id = ? and a.status = 'QUEUED' and p.status = 'PENDING'
					and p.provider = 'MERCADO_PAGO'
				on conflict (attempt_id) do nothing
				""", encrypted.ciphertext(), encrypted.nonce(), encrypted.keyId(),
				Timestamp.from(now), Timestamp.from(expiresAt), attemptId);
		if (inserted == 1) return;
		Stored existing = jdbc.query("""
				select encrypted_payload, nonce, key_id, expires_at
				from payment.attempt_instruction where attempt_id = ? for update
				""", (rs, row) -> new Stored(rs.getBytes(1), rs.getBytes(2), rs.getString(3),
				rs.getTimestamp(4).toInstant()), attemptId).stream().findFirst().orElse(null);
		if (existing == null) {
			throw new PaymentTransitionException("Attempt is not queued on a pending Mercado Pago Payment");
		}
		if (!existing.expiresAt().isAfter(now)) {
			throw new PaymentTransitionException("Attempt instruction has expired");
		}
		byte[] original = cipher.decrypt(attemptId, existing.ciphertext(), existing.nonce(), existing.keyId());
		try {
			if (!MessageDigest.isEqual(original, instruction)) {
				throw new PaymentTransitionException("Conflicting instruction for attempt");
			}
		} finally {
			Arrays.fill(original, (byte) 0);
		}
	}

	@Override
	@Transactional
	public Optional<byte[]> read(UUID attemptId) {
		if (attemptId == null) throw new PaymentValidationException("Attempt id is required");
		Stored stored = jdbc.query("""
				select encrypted_payload, nonce, key_id, expires_at
				from payment.attempt_instruction where attempt_id = ? for update
				""", (rs, row) -> new Stored(rs.getBytes(1), rs.getBytes(2), rs.getString(3),
				rs.getTimestamp(4).toInstant()), attemptId).stream().findFirst().orElse(null);
		if (stored == null) return Optional.empty();
		if (!stored.expiresAt().isAfter(clock.instant())) {
			delete(attemptId);
			return Optional.empty();
		}
		return Optional.of(cipher.decrypt(attemptId, stored.ciphertext(), stored.nonce(), stored.keyId()));
	}

	@Override
	@Transactional
	public void delete(UUID attemptId) {
		if (attemptId == null) throw new PaymentValidationException("Attempt id is required");
		jdbc.update("delete from payment.attempt_instruction where attempt_id = ?", attemptId);
	}

	@Override
	@Transactional
	public int deleteExpired() {
		return jdbc.update("delete from payment.attempt_instruction where expires_at <= ?",
				Timestamp.from(clock.instant()));
	}

	private record Stored(byte[] ciphertext, byte[] nonce, String keyId, Instant expiresAt) { }
}
