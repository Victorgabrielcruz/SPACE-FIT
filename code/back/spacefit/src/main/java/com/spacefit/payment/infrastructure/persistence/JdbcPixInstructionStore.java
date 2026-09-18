package com.spacefit.payment.infrastructure.persistence;

import com.spacefit.payment.PixInstructionsView;
import com.spacefit.payment.application.port.PixInstructionStore;
import com.spacefit.payment.domain.PaymentTransitionException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Repository
class JdbcPixInstructionStore implements PixInstructionStore {
	private final JdbcTemplate jdbc;

	JdbcPixInstructionStore(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	@Transactional(propagation = Propagation.MANDATORY)
	public void save(PixInstructionsView instructions) {
		int inserted = jdbc.update("""
				insert into payment.pix_instruction
					(attempt_id, copy_and_paste, qr_code_base64, ticket_url, expires_at)
				select a.id, ?, ?, ?, ? from payment.payment_attempt a
				join payment.payment p on p.id = a.payment_id
				where a.id = ? and a.payment_id = ? and a.method = 'PIX'
					and a.status = 'PENDING_PROVIDER' and p.provider = 'MERCADO_PAGO'
				on conflict (attempt_id) do nothing
				""", instructions.copyAndPaste(), instructions.qrCodeBase64(),
				instructions.ticketUrl(), instructions.expiresAt() == null
						? null : Timestamp.from(instructions.expiresAt()),
				instructions.attemptId(), instructions.paymentId());
		if (inserted == 1) return;
		PixInstructionsView existing = findByAttemptId(instructions.attemptId()).orElse(null);
		if (!Objects.equals(existing, instructions)) {
			throw new PaymentTransitionException("Conflicting Pix instructions for attempt");
		}
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<PixInstructionsView> findByAttemptId(UUID attemptId) {
		return jdbc.query("""
				select a.payment_id, i.attempt_id, i.copy_and_paste, i.qr_code_base64,
					i.ticket_url, i.expires_at
				from payment.pix_instruction i
				join payment.payment_attempt a on a.id = i.attempt_id
				where i.attempt_id = ?
				""", (rs, row) -> new PixInstructionsView(
				(UUID) rs.getObject(1), (UUID) rs.getObject(2), rs.getString(3),
				rs.getString(4), rs.getString(5), rs.getTimestamp(6) == null
						? null : rs.getTimestamp(6).toInstant()), attemptId)
				.stream().findFirst();
	}
}
