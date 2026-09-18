package com.spacefit.payment.infrastructure.persistence;

import com.spacefit.payment.application.port.OrderWebhookInbox;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
class JdbcOrderWebhookInbox implements OrderWebhookInbox {
	private final JdbcTemplate jdbc;

	JdbcOrderWebhookInbox(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	public void receive(String requestId, String externalOrderId, String signatureTimestamp) {
		jdbc.update("""
				insert into payment.order_webhook_inbox
					(request_id, external_order_id, signature_ts, received_at)
				values (?, ?, ?, now())
				on conflict (request_id) do nothing
				""", requestId, externalOrderId, signatureTimestamp);
	}

	@Override
	public List<Claim> claim(int limit) {
		return jdbc.query("""
				with selected as (
				    select request_id from payment.order_webhook_inbox
				    where processed_at is null and next_attempt_at <= now()
				        and (lease_until is null or lease_until <= now())
				    order by next_attempt_at, received_at, request_id
				    limit ?
				    for update skip locked
				)
				update payment.order_webhook_inbox i
				set lease_until = now() + interval '45 seconds', attempts = i.attempts + 1
				from selected s where i.request_id = s.request_id
				returning i.request_id, i.external_order_id, i.attempts
				""", (rs, row) -> new Claim(rs.getString(1), rs.getString(2), rs.getInt(3)), limit);
	}

	@Override
	public void complete(Claim claim) {
		jdbc.update("""
				update payment.order_webhook_inbox
				set processed_at = now(), lease_until = null
				where request_id = ? and attempts = ? and processed_at is null
				""", claim.requestId(), claim.attempts());
	}

	@Override
	public void retry(Claim claim, int delaySeconds) {
		jdbc.update("""
				update payment.order_webhook_inbox
				set next_attempt_at = now() + (? * interval '1 second'), lease_until = null
				where request_id = ? and attempts = ? and processed_at is null
				""", delaySeconds, claim.requestId(), claim.attempts());
	}
}
