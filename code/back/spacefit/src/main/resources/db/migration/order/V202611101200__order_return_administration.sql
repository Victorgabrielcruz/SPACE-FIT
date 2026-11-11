CREATE TABLE orders.return_admin_operation (
    id UUID PRIMARY KEY,
    sequence BIGINT GENERATED ALWAYS AS IDENTITY UNIQUE,
    order_id UUID NOT NULL REFERENCES orders.checkout_order(id) ON DELETE RESTRICT,
    return_id UUID,
    return_item_id UUID,
    action VARCHAR(20) NOT NULL,
    result VARCHAR(24),
    reason VARCHAR(280),
    arrival_link VARCHAR(12),
    evidence_id UUID NOT NULL,
    prerequisite_id UUID,
    prerequisite_action VARCHAR(20),
    actor_id UUID NOT NULL,
    correlation_id UUID NOT NULL,
    recorded_at TIMESTAMPTZ NOT NULL DEFAULT clock_timestamp(),
    transition_after BIGINT NOT NULL CHECK (transition_after >= 0),
    command JSONB NOT NULL CHECK (jsonb_typeof(command) = 'object'),
    CONSTRAINT ck_return_admin_reason CHECK (reason IS NULL OR (
        char_length(reason) BETWEEN 1 AND 280 AND reason = btrim(reason)
        AND reason !~ '[[:cntrl:]]' AND reason !~ '^[[:space:]]*$')),
    CONSTRAINT ck_return_admin_reason_required CHECK (
        NOT (action IN ('REVIEW', 'REPORT_ARRIVAL') OR (action IN ('INSPECT', 'RESOLVE') AND result = 'HOLD_FOR_EVALUATION'))
        OR reason IS NOT NULL),
    UNIQUE (id, return_id, return_item_id, action),
    FOREIGN KEY (return_id, order_id) REFERENCES orders.return_process(id, order_id) ON DELETE RESTRICT,
    FOREIGN KEY (return_id, return_item_id) REFERENCES orders.return_item(return_id, id) ON DELETE RESTRICT,
    FOREIGN KEY (prerequisite_id, return_id, return_item_id, prerequisite_action)
        REFERENCES orders.return_admin_operation(id, return_id, return_item_id, action) ON DELETE RESTRICT,
    CONSTRAINT ck_return_admin_shape CHECK (
        (action IN ('REVIEW', 'AUTHORIZE') AND return_id IS NOT NULL AND return_item_id IS NULL
            AND result IS NULL AND arrival_link IS NULL AND prerequisite_id IS NULL AND prerequisite_action IS NULL)
        OR (action = 'RECEIVE' AND return_id IS NOT NULL AND return_item_id IS NOT NULL
            AND result IS NULL AND arrival_link IS NULL AND prerequisite_id IS NULL AND prerequisite_action IS NULL)
        OR (action = 'INSPECT' AND return_id IS NOT NULL AND return_item_id IS NOT NULL
            AND result IN ('SELLABLE', 'NOT_SELLABLE', 'HOLD_FOR_EVALUATION') AND result IS NOT NULL
            AND arrival_link IS NULL AND prerequisite_id IS NOT NULL AND prerequisite_action = 'RECEIVE' AND prerequisite_action IS NOT NULL)
        OR (action = 'RESOLVE' AND return_id IS NOT NULL AND return_item_id IS NOT NULL
            AND result IN ('REFUND_DUE', 'HOLD_FOR_EVALUATION') AND result IS NOT NULL
            AND arrival_link IS NULL AND prerequisite_id IS NOT NULL AND prerequisite_action = 'INSPECT' AND prerequisite_action IS NOT NULL)
        OR (action = 'REPORT_ARRIVAL' AND result IS NULL AND prerequisite_id IS NULL AND prerequisite_action IS NULL
            AND arrival_link IS NOT NULL AND (
                (arrival_link = 'CONFIRMED' AND return_id IS NOT NULL AND return_item_id IS NOT NULL)
                OR (arrival_link IN ('UNCERTAIN', 'UNMATCHED') AND return_item_id IS NULL)))
    )
);

CREATE UNIQUE INDEX uk_return_item_receipt ON orders.return_admin_operation(return_id, return_item_id) WHERE action = 'RECEIVE';
CREATE INDEX ix_return_admin_order_sequence ON orders.return_admin_operation(order_id, sequence);
CREATE INDEX ix_return_admin_item_action ON orders.return_admin_operation(return_id, return_item_id, action, sequence DESC);
CREATE INDEX ix_return_arrival_guard ON orders.return_admin_operation(order_id, return_id, return_item_id)
    WHERE action = 'REPORT_ARRIVAL';
CREATE TRIGGER tr_return_admin_operation_immutable BEFORE UPDATE OR DELETE ON orders.return_admin_operation
    FOR EACH ROW EXECUTE FUNCTION orders.reject_return_transition_mutation();
