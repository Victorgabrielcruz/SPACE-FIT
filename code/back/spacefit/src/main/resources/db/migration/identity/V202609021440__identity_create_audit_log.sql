CREATE TABLE identity.audit_log (
    id UUID NOT NULL,
    user_id UUID NULL,
    action VARCHAR(80) NOT NULL,
    resource_type VARCHAR(80) NOT NULL,
    resource_id VARCHAR(160) NOT NULL,
    timestamp TIMESTAMPTZ NOT NULL,
    correlation_id UUID NOT NULL,
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    CONSTRAINT pk_identity_audit_log PRIMARY KEY (id),
    CONSTRAINT fk_identity_audit_log_user
        FOREIGN KEY (user_id) REFERENCES identity.app_user (id) ON DELETE SET NULL,
    CONSTRAINT ck_identity_audit_log_action CHECK (action IN (
        'STOCK_ADJUSTED', 'PRODUCT_PRICE_CHANGED', 'PRODUCT_DEACTIVATED',
        'ORDER_CANCELLED', 'ORDER_PICKUP_COMPLETED', 'ORDER_MANUALLY_COMPLETED',
        'USER_ROLE_CHANGED', 'USER_PERMISSION_CHANGED', 'USER_STATUS_CHANGED',
        'OWNER_BOOTSTRAPPED', 'COUNTER_SALE_COMPLETED', 'REPORT_SUMMARIES_REBUILT'
    )),
    CONSTRAINT ck_identity_audit_log_resource_type_not_blank CHECK (btrim(resource_type) <> ''),
    CONSTRAINT ck_identity_audit_log_resource_id_not_blank CHECK (btrim(resource_id) <> ''),
    CONSTRAINT ck_identity_audit_log_metadata_object CHECK (jsonb_typeof(metadata) = 'object'),
    CONSTRAINT ck_identity_audit_log_metadata_size CHECK (octet_length(metadata::text) <= 8192)
);

CREATE INDEX ix_identity_audit_log_actor_timestamp
    ON identity.audit_log (user_id, timestamp DESC);
CREATE INDEX ix_identity_audit_log_resource
    ON identity.audit_log (resource_type, resource_id, timestamp DESC);
CREATE INDEX ix_identity_audit_log_action_timestamp
    ON identity.audit_log (action, timestamp DESC);
CREATE INDEX ix_identity_audit_log_correlation
    ON identity.audit_log (correlation_id);

CREATE FUNCTION identity.reject_audit_log_mutation()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    RAISE EXCEPTION 'identity.audit_log is append-only' USING ERRCODE = '55000';
END;
$$;

CREATE TRIGGER tr_identity_audit_log_append_only
BEFORE UPDATE OR DELETE ON identity.audit_log
FOR EACH ROW EXECUTE FUNCTION identity.reject_audit_log_mutation();
