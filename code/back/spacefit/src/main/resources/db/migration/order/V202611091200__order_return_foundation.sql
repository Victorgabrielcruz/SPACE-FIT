CREATE TABLE orders.return_process (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES orders.checkout_order(id) ON DELETE RESTRICT,
    category VARCHAR(24) NOT NULL CHECK (category IN ('RIGHT_OF_WITHDRAWAL', 'DEFECT_OR_NONCONFORMITY', 'COMMERCIAL')),
    status VARCHAR(16) NOT NULL CHECK (status IN ('REQUESTED', 'UNDER_REVIEW', 'AWAITING_RETURN', 'WITHDRAWN')),
    requested_by UUID NOT NULL,
    requested_at TIMESTAMPTZ NOT NULL,
    UNIQUE (id, order_id)
);

CREATE INDEX ix_return_process_order ON orders.return_process(order_id, requested_at, id);

CREATE TABLE orders.return_item (
    id UUID PRIMARY KEY,
    return_id UUID NOT NULL,
    order_id UUID NOT NULL,
    order_item_id UUID NOT NULL,
    quantity BIGINT NOT NULL CHECK (quantity > 0),
    status VARCHAR(16) NOT NULL CHECK (status IN ('REQUESTED', 'AWAITING_RETURN', 'RECEIVED', 'WITHDRAWN')),
    FOREIGN KEY (return_id, order_id) REFERENCES orders.return_process(id, order_id) ON DELETE RESTRICT,
    FOREIGN KEY (order_id, order_item_id) REFERENCES orders.checkout_order_item(order_id, cart_item_id) ON DELETE RESTRICT,
    UNIQUE (return_id, order_item_id),
    UNIQUE (return_id, id)
);

CREATE INDEX ix_return_item_eligibility ON orders.return_item(order_id, order_item_id)
    WHERE status IN ('AWAITING_RETURN', 'RECEIVED');

CREATE TABLE orders.return_transition (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    return_id UUID NOT NULL REFERENCES orders.return_process(id) ON DELETE RESTRICT,
    return_item_id UUID,
    kind VARCHAR(20) NOT NULL,
    actor_id UUID NOT NULL,
    correlation_id UUID NOT NULL,
    recorded_at TIMESTAMPTZ NOT NULL,
    evidence_id UUID,
    FOREIGN KEY (return_id, return_item_id) REFERENCES orders.return_item(return_id, id) ON DELETE RESTRICT,
    CHECK (
        (kind IN ('REQUESTED', 'AUTHORIZED', 'WITHDRAWN', 'WITHDRAWAL_REVIEW') AND return_item_id IS NULL AND evidence_id IS NULL)
        OR (kind = 'REVIEW_STARTED' AND return_item_id IS NULL AND evidence_id IS NOT NULL)
        OR (kind IN ('ITEM_WITHDRAWN', 'WITHDRAWAL_VERIFIED') AND return_item_id IS NOT NULL AND evidence_id IS NOT NULL)
    )
);

CREATE INDEX ix_return_transition_history ON orders.return_transition(return_id, id);

CREATE FUNCTION orders.reject_return_transition_mutation() RETURNS TRIGGER LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'Return transition history is append-only' USING ERRCODE = '23000';
END;
$$;

CREATE TRIGGER tr_return_transition_immutable BEFORE UPDATE OR DELETE ON orders.return_transition
    FOR EACH ROW EXECUTE FUNCTION orders.reject_return_transition_mutation();
