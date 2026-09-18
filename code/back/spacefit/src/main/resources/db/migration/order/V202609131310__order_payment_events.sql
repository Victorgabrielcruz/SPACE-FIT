ALTER TABLE orders.checkout_order DROP CONSTRAINT ck_checkout_status;
ALTER TABLE orders.checkout_order ADD CONSTRAINT ck_checkout_status
    CHECK (status IN ('PENDING_PAYMENT', 'PAID', 'CANCELLED'));

ALTER TABLE orders.checkout_order
    ADD COLUMN payment_status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    ADD COLUMN payment_resolved_at TIMESTAMPTZ,
    ADD COLUMN updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0;

ALTER TABLE orders.checkout_order ADD CONSTRAINT ck_checkout_payment_state CHECK (
    (status = 'PENDING_PAYMENT' AND payment_status = 'PENDING' AND payment_resolved_at IS NULL)
    OR (status = 'PAID' AND payment_status = 'APPROVED' AND payment_resolved_at IS NOT NULL)
    OR (status = 'CANCELLED' AND payment_status = 'REJECTED' AND payment_resolved_at IS NOT NULL)
);

CREATE TABLE event_publication (
    id UUID PRIMARY KEY,
    listener_id TEXT NOT NULL,
    event_type TEXT NOT NULL,
    serialized_event TEXT NOT NULL,
    publication_date TIMESTAMPTZ NOT NULL,
    completion_date TIMESTAMPTZ,
    status TEXT,
    completion_attempts INT,
    last_resubmission_date TIMESTAMPTZ
);
CREATE INDEX event_publication_serialized_event_hash_idx
    ON event_publication USING hash (serialized_event);
CREATE INDEX event_publication_by_completion_date_idx
    ON event_publication (completion_date);
