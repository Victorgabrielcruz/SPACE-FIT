-- Additive: preserve immutable request identity and all historical Orders.
-- A row is a committed local decision and recoverable cause, not completion of its consumers.
CREATE TABLE orders.cancellation_decision (
    cancellation_id UUID PRIMARY KEY REFERENCES orders.cancellation_process(id) ON DELETE RESTRICT,
    confirmed_at TIMESTAMPTZ NOT NULL,
    confirmed_by UUID NOT NULL,
    correlation_id UUID NOT NULL
);
CREATE INDEX ix_cancellation_decision_recovery ON orders.cancellation_decision(confirmed_at,cancellation_id);
CREATE TRIGGER tr_cancellation_decision_immutable BEFORE UPDATE OR DELETE
    ON orders.cancellation_decision FOR EACH ROW EXECUTE FUNCTION orders.reject_cancellation_intention_mutation();
COMMENT ON TABLE orders.cancellation_decision IS
    'Immutable local Order cancellation decision; cancellation_id is its stable causal identity. Consumers not yet connected.';
