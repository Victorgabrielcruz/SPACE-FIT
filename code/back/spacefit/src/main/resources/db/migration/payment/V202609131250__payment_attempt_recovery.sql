ALTER TABLE payment.payment_attempt
    ADD COLUMN recovery_next_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN recovery_lease_until TIMESTAMPTZ,
    ADD COLUMN recovery_attempts INTEGER NOT NULL DEFAULT 0,
    ADD CONSTRAINT ck_payment_attempt_recovery_attempts CHECK (recovery_attempts >= 0);

CREATE INDEX ix_payment_attempt_recovery
    ON payment.payment_attempt (recovery_next_at, created_at, id)
    WHERE status IN ('QUEUED', 'PROCESSING', 'RETRYABLE_ERROR', 'PENDING_PROVIDER');
