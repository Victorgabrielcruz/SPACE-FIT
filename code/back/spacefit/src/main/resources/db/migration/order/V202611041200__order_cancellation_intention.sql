-- Foundation only: no Order transition, business effect, notification or completion is implied.
CREATE TABLE orders.cancellation_process (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL UNIQUE REFERENCES orders.checkout_order(id) ON DELETE RESTRICT,
    requested_by UUID NOT NULL,
    requested_at TIMESTAMPTZ NOT NULL,
    correlation_id UUID NOT NULL
);
CREATE INDEX ix_cancellation_requested ON orders.cancellation_process(requested_at,id);

CREATE FUNCTION orders.reject_cancellation_intention_mutation() RETURNS TRIGGER
LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'cancellation intention is immutable' USING ERRCODE = '55000';
END;
$$;
CREATE TRIGGER tr_cancellation_intention_immutable BEFORE UPDATE OR DELETE
    ON orders.cancellation_process FOR EACH ROW EXECUTE FUNCTION orders.reject_cancellation_intention_mutation();
COMMENT ON TABLE orders.cancellation_process IS
    'Immutable request identity/history. Does not confirm local Order cancellation or completion.';
