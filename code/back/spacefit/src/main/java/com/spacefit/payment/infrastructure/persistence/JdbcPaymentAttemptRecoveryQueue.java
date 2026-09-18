package com.spacefit.payment.infrastructure.persistence;

import com.spacefit.payment.application.port.PaymentAttemptRecoveryQueue;
import com.spacefit.payment.domain.payment.PaymentAttemptStatus;
import com.spacefit.payment.domain.payment.PaymentMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
class JdbcPaymentAttemptRecoveryQueue implements PaymentAttemptRecoveryQueue {
	private final JdbcTemplate jdbc;

	JdbcPaymentAttemptRecoveryQueue(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	public List<Claim> claim(int limit) {
		return jdbc.query("""
				with selected as (
				    select a.id from payment.payment_attempt a
				    join payment.payment p on p.id = a.payment_id
				    where p.provider = 'MERCADO_PAGO' and p.status = 'PENDING'
				      and a.status in ('QUEUED', 'PROCESSING', 'RETRYABLE_ERROR', 'PENDING_PROVIDER')
				      and a.recovery_next_at <= now()
				      and (a.recovery_lease_until is null or a.recovery_lease_until <= now())
				      and (a.status = 'PENDING_PROVIDER'
				           and (a.updated_at <= now() - interval '5 minutes'
				                or a.provider_expires_at <= now())
				           or a.status <> 'PENDING_PROVIDER'
				              and a.updated_at <= now() - interval '90 seconds')
				    order by a.recovery_next_at, a.created_at, a.id
				    limit ? for update of a skip locked
				)
				update payment.payment_attempt a
				set recovery_lease_until = now() + interval '60 seconds',
				    recovery_attempts = a.recovery_attempts + 1
				from selected s where a.id = s.id
				returning a.id, a.payment_id, a.method, a.status, a.external_order_id,
				          a.created_at, a.recovery_attempts
				""", (rs, row) -> new Claim(rs.getObject(1, java.util.UUID.class),
					rs.getObject(2, java.util.UUID.class), PaymentMethod.valueOf(rs.getString(3)),
					PaymentAttemptStatus.valueOf(rs.getString(4)), rs.getString(5),
					rs.getTimestamp(6).toInstant(), rs.getInt(7)), limit);
	}

	@Override
	public void reschedule(Claim claim, int delaySeconds) {
		jdbc.update("""
				update payment.payment_attempt
				set recovery_next_at = now() + (? * interval '1 second'), recovery_lease_until = null
				where id = ? and recovery_attempts = ?
				""", delaySeconds, claim.attemptId(), claim.recoveryAttempts());
	}
}
