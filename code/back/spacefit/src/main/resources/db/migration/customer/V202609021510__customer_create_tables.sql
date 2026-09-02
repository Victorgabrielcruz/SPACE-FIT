CREATE TABLE customer.customer (
    id UUID NOT NULL,
    user_id UUID NOT NULL,
    full_name VARCHAR(160) NOT NULL,
    phone VARCHAR(16),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT pk_customer_customer PRIMARY KEY (id),
    CONSTRAINT uk_customer_user_id UNIQUE (user_id),
    CONSTRAINT ck_customer_full_name
        CHECK (full_name = btrim(full_name) AND char_length(full_name) BETWEEN 2 AND 160),
    CONSTRAINT ck_customer_phone
        CHECK (phone IS NULL OR phone ~ '^[+]?[0-9]{8,15}$'),
    CONSTRAINT ck_customer_version CHECK (version >= 0),
    CONSTRAINT ck_customer_timestamps CHECK (updated_at >= created_at)
);

CREATE INDEX ix_customer_active_name
    ON customer.customer (active, lower(full_name));

CREATE INDEX ix_customer_created_at
    ON customer.customer (created_at DESC, id);

CREATE TABLE customer.address (
    id UUID NOT NULL,
    customer_id UUID NOT NULL,
    label VARCHAR(60),
    recipient_name VARCHAR(160) NOT NULL,
    postal_code VARCHAR(8) NOT NULL,
    street VARCHAR(160) NOT NULL,
    number VARCHAR(30) NOT NULL,
    complement VARCHAR(120),
    neighborhood VARCHAR(100) NOT NULL,
    city VARCHAR(100) NOT NULL,
    state VARCHAR(2) NOT NULL,
    country VARCHAR(2) NOT NULL DEFAULT 'BR',
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_customer_address PRIMARY KEY (id),
    CONSTRAINT fk_customer_address_customer
        FOREIGN KEY (customer_id) REFERENCES customer.customer (id) ON DELETE CASCADE,
    CONSTRAINT ck_customer_address_label
        CHECK (label IS NULL OR (label = btrim(label) AND char_length(label) BETWEEN 1 AND 60)),
    CONSTRAINT ck_customer_address_recipient
        CHECK (recipient_name = btrim(recipient_name) AND char_length(recipient_name) BETWEEN 2 AND 160),
    CONSTRAINT ck_customer_address_postal_code CHECK (postal_code ~ '^[0-9]{8}$'),
    CONSTRAINT ck_customer_address_street
        CHECK (street = btrim(street) AND char_length(street) BETWEEN 2 AND 160),
    CONSTRAINT ck_customer_address_number
        CHECK (number = btrim(number) AND char_length(number) BETWEEN 1 AND 30),
    CONSTRAINT ck_customer_address_complement
        CHECK (complement IS NULL OR (complement = btrim(complement) AND char_length(complement) BETWEEN 1 AND 120)),
    CONSTRAINT ck_customer_address_neighborhood
        CHECK (neighborhood = btrim(neighborhood) AND char_length(neighborhood) BETWEEN 2 AND 100),
    CONSTRAINT ck_customer_address_city
        CHECK (city = btrim(city) AND char_length(city) BETWEEN 2 AND 100),
    CONSTRAINT ck_customer_address_state CHECK (
        state IN ('AC', 'AL', 'AP', 'AM', 'BA', 'CE', 'DF', 'ES', 'GO',
                  'MA', 'MT', 'MS', 'MG', 'PA', 'PB', 'PR', 'PE', 'PI',
                  'RJ', 'RN', 'RS', 'RO', 'RR', 'SC', 'SP', 'SE', 'TO')
    ),
    CONSTRAINT ck_customer_address_country CHECK (country = 'BR'),
    CONSTRAINT ck_customer_address_timestamps CHECK (updated_at >= created_at)
);

CREATE INDEX ix_customer_address_customer_created
    ON customer.address (customer_id, created_at, id);

CREATE UNIQUE INDEX ux_customer_address_one_primary
    ON customer.address (customer_id)
    WHERE is_primary = TRUE;

COMMENT ON COLUMN customer.customer.user_id IS
    'External Identity user id; unique but intentionally has no cross-module foreign key';

COMMENT ON INDEX customer.ux_customer_address_one_primary IS
    'Database-level guarantee of at most one primary address per customer';
