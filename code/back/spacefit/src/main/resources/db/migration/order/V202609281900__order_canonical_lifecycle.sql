-- PAID and previously rejected CANCELLED rows remain historical facts. Their missing
-- actor/timestamp columns are intentionally not fabricated during this migration.
ALTER TABLE orders.checkout_order
    ADD COLUMN legacy_lifecycle BOOLEAN NOT NULL DEFAULT false,
    ADD COLUMN in_preparation_at TIMESTAMPTZ,
    ADD COLUMN in_preparation_actor_id UUID,
    ADD COLUMN in_preparation_correlation_id UUID,
    ADD COLUMN shipped_at TIMESTAMPTZ,
    ADD COLUMN shipped_actor_id UUID,
    ADD COLUMN shipped_correlation_id UUID,
    ADD COLUMN delivered_at TIMESTAMPTZ,
    ADD COLUMN delivered_actor_id UUID,
    ADD COLUMN delivered_correlation_id UUID,
    ADD COLUMN cancelled_at TIMESTAMPTZ,
    ADD COLUMN cancelled_actor_id UUID,
    ADD COLUMN cancelled_correlation_id UUID;

UPDATE orders.checkout_order SET legacy_lifecycle = true
WHERE status IN ('PAID', 'CANCELLED');

ALTER TABLE orders.checkout_order DROP CONSTRAINT ck_checkout_status;
ALTER TABLE orders.checkout_order ADD CONSTRAINT ck_checkout_status CHECK (
    status IN ('PENDING_PAYMENT', 'PAID', 'IN_PREPARATION', 'SHIPPED', 'DELIVERED', 'CANCELLED')
);

ALTER TABLE orders.checkout_order DROP CONSTRAINT ck_checkout_payment_state;
ALTER TABLE orders.checkout_order ADD CONSTRAINT ck_checkout_payment_state CHECK (
    (status = 'PENDING_PAYMENT' AND payment_status = 'PENDING' AND payment_resolved_at IS NULL)
    OR (status IN ('PAID', 'IN_PREPARATION', 'SHIPPED', 'DELIVERED')
        AND payment_status = 'APPROVED' AND payment_resolved_at IS NOT NULL)
    OR (status = 'CANCELLED' AND payment_status = 'REJECTED'
        AND payment_resolved_at IS NOT NULL)
    OR (status = 'CANCELLED' AND payment_status = 'APPROVED'
        AND payment_resolved_at IS NOT NULL)
);

ALTER TABLE orders.checkout_order ADD CONSTRAINT ck_checkout_lifecycle_audit CHECK (
    (NOT legacy_lifecycle OR status IN ('PAID', 'CANCELLED'))
    AND (status <> 'PAID' OR legacy_lifecycle)
    AND (NOT legacy_lifecycle OR
        (in_preparation_at IS NULL AND shipped_at IS NULL
            AND delivered_at IS NULL AND cancelled_at IS NULL))
    AND (in_preparation_at IS NULL) = (in_preparation_actor_id IS NULL)
    AND (in_preparation_at IS NULL) = (in_preparation_correlation_id IS NULL)
    AND (shipped_at IS NULL) = (shipped_actor_id IS NULL)
    AND (shipped_at IS NULL) = (shipped_correlation_id IS NULL)
    AND (delivered_at IS NULL) = (delivered_actor_id IS NULL)
    AND (delivered_at IS NULL) = (delivered_correlation_id IS NULL)
    AND (cancelled_at IS NULL) = (cancelled_actor_id IS NULL)
    AND (cancelled_at IS NULL) = (cancelled_correlation_id IS NULL)
    AND (status NOT IN ('PENDING_PAYMENT', 'PAID') OR
        (in_preparation_at IS NULL AND shipped_at IS NULL
            AND delivered_at IS NULL AND cancelled_at IS NULL))
    AND (status NOT IN ('IN_PREPARATION', 'SHIPPED', 'DELIVERED') OR
        (in_preparation_at IS NOT NULL AND in_preparation_at = payment_resolved_at))
    AND (status <> 'IN_PREPARATION' OR
        (shipped_at IS NULL AND delivered_at IS NULL AND cancelled_at IS NULL))
    AND (status <> 'SHIPPED' OR
        (shipped_at IS NOT NULL AND shipped_at >= in_preparation_at
            AND delivered_at IS NULL AND cancelled_at IS NULL))
    AND (status <> 'DELIVERED' OR
        (shipped_at IS NOT NULL AND shipped_at >= in_preparation_at
            AND delivered_at IS NOT NULL AND delivered_at >= shipped_at
            AND cancelled_at IS NULL))
    AND (status <> 'CANCELLED' OR
        (shipped_at IS NULL AND delivered_at IS NULL
            AND (legacy_lifecycle OR cancelled_at IS NOT NULL)
            AND (payment_status <> 'APPROVED' OR
                (in_preparation_at IS NOT NULL AND cancelled_at IS NOT NULL
                    AND cancelled_at >= in_preparation_at))))
);
