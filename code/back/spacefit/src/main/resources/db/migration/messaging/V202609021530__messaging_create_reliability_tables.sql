CREATE TABLE messaging.outbound_message (
    event_id UUID NOT NULL,
    event_type VARCHAR(120) NOT NULL,
    event_version INTEGER NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL,
    correlation_id UUID NOT NULL,
    aggregate_id UUID NOT NULL,
    payload JSONB NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    attempts INTEGER NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMPTZ NOT NULL,
    published_at TIMESTAMPTZ NULL,
    last_error VARCHAR(255) NULL,
    CONSTRAINT pk_messaging_outbound_message PRIMARY KEY (event_id),
    CONSTRAINT ck_messaging_outbound_type CHECK (event_type ~ '^[A-Za-z][A-Za-z0-9.-]{2,119}$'),
    CONSTRAINT ck_messaging_outbound_version CHECK (event_version > 0),
    CONSTRAINT ck_messaging_outbound_status CHECK (status IN ('PENDING', 'FAILED', 'PUBLISHED')),
    CONSTRAINT ck_messaging_outbound_attempts CHECK (attempts >= 0),
    CONSTRAINT ck_messaging_outbound_publication CHECK (
        (status = 'PUBLISHED' AND published_at IS NOT NULL)
        OR (status <> 'PUBLISHED' AND published_at IS NULL)
    )
);

CREATE INDEX ix_messaging_outbound_dispatch
    ON messaging.outbound_message (next_attempt_at, occurred_at)
    WHERE status IN ('PENDING', 'FAILED');

CREATE TABLE messaging.processed_message (
    consumer_name VARCHAR(120) NOT NULL,
    event_id UUID NOT NULL,
    event_type VARCHAR(120) NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_messaging_processed_message PRIMARY KEY (consumer_name, event_id),
    CONSTRAINT ck_messaging_processed_consumer CHECK (btrim(consumer_name) <> ''),
    CONSTRAINT ck_messaging_processed_type CHECK (event_type ~ '^[A-Za-z][A-Za-z0-9.-]{2,119}$')
);

CREATE INDEX ix_messaging_processed_type_time
    ON messaging.processed_message (event_type, processed_at DESC);
