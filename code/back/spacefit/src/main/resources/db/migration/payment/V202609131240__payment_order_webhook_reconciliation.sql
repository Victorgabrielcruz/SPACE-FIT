ALTER TABLE payment.order_webhook_inbox
    ADD COLUMN processed_at TIMESTAMPTZ,
    ADD COLUMN next_attempt_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN lease_until TIMESTAMPTZ,
    ADD COLUMN attempts INTEGER NOT NULL DEFAULT 0,
    ADD CONSTRAINT ck_payment_order_webhook_attempts CHECK (attempts >= 0);

DROP INDEX payment.ix_payment_order_webhook_pending;
CREATE INDEX ix_payment_order_webhook_pending
    ON payment.order_webhook_inbox (next_attempt_at, received_at, request_id)
    WHERE processed_at IS NULL;
