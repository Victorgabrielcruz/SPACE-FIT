-- Compatible with Spring Session JDBC 4.1 PostgreSQL schema.
CREATE TABLE identity.spring_session (
    primary_id CHAR(36) NOT NULL,
    session_id CHAR(36) NOT NULL,
    creation_time BIGINT NOT NULL,
    last_access_time BIGINT NOT NULL,
    max_inactive_interval INTEGER NOT NULL,
    expiry_time BIGINT NOT NULL,
    principal_name VARCHAR(100) NULL,
    CONSTRAINT pk_identity_spring_session PRIMARY KEY (primary_id),
    CONSTRAINT uk_identity_spring_session_id UNIQUE (session_id),
    CONSTRAINT ck_identity_spring_session_interval_nonnegative CHECK (max_inactive_interval >= 0)
);

CREATE INDEX ix_identity_spring_session_expiry
    ON identity.spring_session (expiry_time);
CREATE INDEX ix_identity_spring_session_principal
    ON identity.spring_session (principal_name) WHERE principal_name IS NOT NULL;

CREATE TABLE identity.spring_session_attributes (
    session_primary_id CHAR(36) NOT NULL,
    attribute_name VARCHAR(200) NOT NULL,
    attribute_bytes BYTEA NOT NULL,
    CONSTRAINT pk_identity_spring_session_attributes
        PRIMARY KEY (session_primary_id, attribute_name),
    CONSTRAINT fk_identity_spring_session_attributes_session
        FOREIGN KEY (session_primary_id)
        REFERENCES identity.spring_session (primary_id) ON DELETE CASCADE
);

CREATE INDEX ix_identity_spring_session_attributes_session
    ON identity.spring_session_attributes (session_primary_id);
