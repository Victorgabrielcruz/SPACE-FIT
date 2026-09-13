CREATE TABLE payment.payment (
    id UUID NOT NULL,
    reference_type VARCHAR(20) NOT NULL,
    reference_id UUID NOT NULL,
    provider VARCHAR(20) NOT NULL,
    status VARCHAR(16) NOT NULL,
    amount NUMERIC(19, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    failure_code VARCHAR(24),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT pk_payment PRIMARY KEY (id),
    CONSTRAINT uk_payment_reference UNIQUE (reference_type, reference_id),
    CONSTRAINT ck_payment_reference_type CHECK (reference_type IN ('ORDER', 'COUNTER_SALE')),
    CONSTRAINT ck_payment_provider CHECK (provider IN ('FAKE', 'MERCADO_PAGO')),
    CONSTRAINT ck_payment_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED', 'REFUNDED')),
    CONSTRAINT ck_payment_amount CHECK (amount > 0),
    CONSTRAINT ck_payment_currency CHECK (currency = 'BRL'),
    CONSTRAINT ck_payment_failure CHECK (
        (status = 'REJECTED' AND failure_code IS NOT NULL
            AND failure_code IN ('DECLINED', 'EXPIRED', 'FRAUD_REJECTED'))
        OR (status <> 'REJECTED' AND failure_code IS NULL)
    ),
    CONSTRAINT ck_payment_timestamps CHECK (updated_at >= created_at),
    CONSTRAINT ck_payment_version CHECK (version >= 0)
);

CREATE INDEX ix_payment_status_created
    ON payment.payment (status, created_at DESC, id);

CREATE INDEX ix_payment_provider_created
    ON payment.payment (provider, created_at DESC, id);

COMMENT ON COLUMN payment.payment.reference_id IS
    'External Order or CounterSale id; intentionally has no cross-module foreign key';

CREATE TABLE payment.payment_attempt (
    id UUID NOT NULL,
    payment_id UUID NOT NULL,
    client_request_id UUID NOT NULL,
    method VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL,
    external_order_id VARCHAR(128),
    external_payment_id VARCHAR(128),
    failure_code VARCHAR(24),
    provider_expires_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT pk_payment_attempt PRIMARY KEY (id),
    CONSTRAINT fk_payment_attempt_payment
        FOREIGN KEY (payment_id) REFERENCES payment.payment (id),
    CONSTRAINT uk_payment_attempt_client_request UNIQUE (payment_id, client_request_id),
    CONSTRAINT ck_payment_attempt_method CHECK (method IN ('FAKE', 'CREDIT_CARD', 'DEBIT_CARD', 'PIX')),
    CONSTRAINT ck_payment_attempt_status CHECK (status IN (
        'QUEUED', 'PROCESSING', 'PENDING_PROVIDER', 'APPROVED', 'REJECTED', 'RETRYABLE_ERROR', 'CANCELLED'
    )),
    CONSTRAINT ck_payment_attempt_external_order CHECK (
        external_order_id IS NULL OR (external_order_id = btrim(external_order_id) AND external_order_id <> '')
    ),
    CONSTRAINT ck_payment_attempt_external_payment CHECK (
        external_payment_id IS NULL OR (external_payment_id = btrim(external_payment_id) AND external_payment_id <> '')
    ),
    CONSTRAINT ck_payment_attempt_failure CHECK (
        (status = 'REJECTED' AND failure_code IS NOT NULL
            AND failure_code IN ('DECLINED', 'EXPIRED', 'FRAUD_REJECTED'))
        OR (status <> 'REJECTED' AND failure_code IS NULL)
    ),
    CONSTRAINT ck_payment_attempt_expiry CHECK (
        provider_expires_at IS NULL OR status IN ('PENDING_PROVIDER', 'APPROVED', 'REJECTED')
    ),
    CONSTRAINT ck_payment_attempt_timestamps CHECK (updated_at >= created_at),
    CONSTRAINT ck_payment_attempt_version CHECK (version >= 0)
);

CREATE UNIQUE INDEX uk_payment_attempt_external_order
    ON payment.payment_attempt (external_order_id)
    WHERE external_order_id IS NOT NULL;

CREATE UNIQUE INDEX uk_payment_attempt_one_active
    ON payment.payment_attempt (payment_id)
    WHERE status IN ('QUEUED', 'PROCESSING', 'PENDING_PROVIDER', 'RETRYABLE_ERROR');

CREATE INDEX ix_payment_attempt_payment_created
    ON payment.payment_attempt (payment_id, created_at DESC, id);

CREATE INDEX ix_payment_attempt_status_updated
    ON payment.payment_attempt (status, updated_at, id);

CREATE TABLE payment.attempt_instruction (
    attempt_id UUID NOT NULL,
    encrypted_payload BYTEA NOT NULL,
    nonce BYTEA NOT NULL,
    key_id VARCHAR(100) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_payment_attempt_instruction PRIMARY KEY (attempt_id),
    CONSTRAINT fk_payment_attempt_instruction_attempt
        FOREIGN KEY (attempt_id) REFERENCES payment.payment_attempt (id) ON DELETE CASCADE,
    CONSTRAINT ck_payment_instruction_payload CHECK (octet_length(encrypted_payload) > 16),
    CONSTRAINT ck_payment_instruction_nonce CHECK (octet_length(nonce) = 12),
    CONSTRAINT ck_payment_instruction_key_id CHECK (key_id = btrim(key_id) AND key_id <> ''),
    CONSTRAINT ck_payment_instruction_expiry CHECK (expires_at > created_at)
);

CREATE INDEX ix_payment_instruction_expiry
    ON payment.attempt_instruction (expires_at);

COMMENT ON TABLE payment.attempt_instruction IS
    'Short-lived AES-GCM ciphertext only; delete after consumption or expiry, never store a card token in plaintext';

COMMENT ON COLUMN payment.attempt_instruction.key_id IS
    'Non-secret identifier of the encryption key; key material is never stored in payment tables';
