CREATE TABLE payment.order_webhook_inbox (
    request_id VARCHAR(128) NOT NULL,
    external_order_id VARCHAR(128) NOT NULL,
    signature_ts VARCHAR(20) NOT NULL,
    received_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_payment_order_webhook_inbox PRIMARY KEY (request_id),
    CONSTRAINT ck_payment_order_webhook_order_id CHECK (
        external_order_id = btrim(external_order_id) AND external_order_id <> ''
    ),
    CONSTRAINT ck_payment_order_webhook_signature_ts CHECK (signature_ts ~ '^[0-9]+$')
);

CREATE INDEX ix_payment_order_webhook_pending
    ON payment.order_webhook_inbox (received_at, request_id);

COMMENT ON TABLE payment.order_webhook_inbox IS
    'Verified Mercado Pago order notification pointers; provider payload and status are never stored here';
