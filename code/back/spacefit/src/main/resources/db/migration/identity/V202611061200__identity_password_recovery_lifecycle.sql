-- Isolated lifecycle only: no delivery payload, plaintext code, endpoint or account mutation.
CREATE TABLE identity.recovery_identity (
    principal_id UUID PRIMARY KEY REFERENCES identity.app_user(id) ON DELETE RESTRICT
);
CREATE TABLE identity.recovery_process (
    id UUID PRIMARY KEY,
    principal_id UUID NOT NULL REFERENCES identity.recovery_identity(principal_id) ON DELETE RESTRICT,
    created_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    code_hash VARCHAR(100) NOT NULL,
    code_version BIGINT NOT NULL CHECK(code_version>=1),
    failures INTEGER NOT NULL CHECK(failures BETWEEN 0 AND 5),
    consumed_at TIMESTAMPTZ,
    is_current BOOLEAN NOT NULL,
    UNIQUE(id,principal_id),
    CHECK(expires_at=created_at+interval '10 minutes'),
    CHECK(code_hash ~ '^\{bcrypt\}\$2[aby]\$12\$[./A-Za-z0-9]{53}$'),
    CHECK(consumed_at IS NULL OR (failures<5 AND consumed_at>=created_at AND consumed_at<expires_at))
);
CREATE UNIQUE INDEX uk_recovery_current ON identity.recovery_process(principal_id) WHERE is_current;
CREATE TABLE identity.recovery_intention (
    id UUID PRIMARY KEY,
    principal_id UUID NOT NULL REFERENCES identity.recovery_identity(principal_id) ON DELETE RESTRICT,
    process_id UUID NOT NULL,
    code_version BIGINT NOT NULL CHECK(code_version>=1),
    issued_at TIMESTAMPTZ NOT NULL,
    FOREIGN KEY(process_id,principal_id) REFERENCES identity.recovery_process(id,principal_id) ON DELETE RESTRICT,
    UNIQUE(process_id,code_version)
);
CREATE INDEX ix_recovery_quota ON identity.recovery_intention(principal_id,issued_at DESC);
CREATE FUNCTION identity.guard_recovery_process() RETURNS TRIGGER LANGUAGE plpgsql AS $$
BEGIN
    IF TG_OP='DELETE' THEN RAISE EXCEPTION 'recovery history removal requires retention decision'; END IF;
    IF NEW.id<>OLD.id OR NEW.principal_id<>OLD.principal_id OR NEW.created_at<>OLD.created_at
        OR NEW.expires_at<>OLD.expires_at OR NEW.failures<OLD.failures
        OR (NOT OLD.is_current AND NEW.is_current)
        OR (OLD.consumed_at IS NOT NULL AND NEW.consumed_at IS DISTINCT FROM OLD.consumed_at)
        OR (NEW.code_hash<>OLD.code_hash AND (OLD.failures=5 OR OLD.consumed_at IS NOT NULL
            OR NEW.code_version<>OLD.code_version+1))
        OR (NEW.code_hash=OLD.code_hash AND NEW.code_version<>OLD.code_version)
    THEN RAISE EXCEPTION 'invalid recovery lifecycle mutation'; END IF;
    RETURN NEW;
END; $$;
CREATE TRIGGER tr_recovery_process_guard BEFORE UPDATE OR DELETE ON identity.recovery_process
FOR EACH ROW EXECUTE FUNCTION identity.guard_recovery_process();
CREATE FUNCTION identity.guard_recovery_intention() RETURNS TRIGGER LANGUAGE plpgsql AS $$
BEGIN RAISE EXCEPTION 'recovery intention metadata is append-only'; END; $$;
CREATE TRIGGER tr_recovery_intention_guard BEFORE UPDATE OR DELETE ON identity.recovery_intention
FOR EACH ROW EXECUTE FUNCTION identity.guard_recovery_intention();
COMMENT ON TABLE identity.recovery_intention IS 'Quota/idempotency metadata only; not a delivery obligation or proof of email sending.';
