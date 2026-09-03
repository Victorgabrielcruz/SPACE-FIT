CREATE TABLE catalog.stock (
    id UUID NOT NULL,
    product_variant_id UUID NOT NULL,
    quantity BIGINT NOT NULL DEFAULT 0,
    reserved_quantity BIGINT NOT NULL DEFAULT 0,
    minimum_stock BIGINT NOT NULL DEFAULT 0,
    updated_at TIMESTAMPTZ NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT pk_catalog_stock PRIMARY KEY (id),
    CONSTRAINT fk_catalog_stock_variant
        FOREIGN KEY (product_variant_id) REFERENCES catalog.product_variant (id) ON DELETE RESTRICT,
    CONSTRAINT uk_stock_variant UNIQUE (product_variant_id),
    CONSTRAINT ck_catalog_stock_quantities CHECK (
        quantity >= 0 AND reserved_quantity >= 0
        AND minimum_stock >= 0 AND reserved_quantity <= quantity
    ),
    CONSTRAINT ck_catalog_stock_version CHECK (version >= 0)
);

CREATE INDEX ix_catalog_stock_low
    ON catalog.stock ((quantity - reserved_quantity), minimum_stock, product_variant_id);

CREATE TABLE catalog.stock_reservation (
    id UUID NOT NULL,
    reference_type VARCHAR(64) NOT NULL,
    reference_id UUID NOT NULL,
    status VARCHAR(16) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    consumed_at TIMESTAMPTZ,
    released_at TIMESTAMPTZ,
    CONSTRAINT pk_catalog_stock_reservation PRIMARY KEY (id),
    CONSTRAINT uk_reservation_reference UNIQUE (reference_type, reference_id),
    CONSTRAINT ck_catalog_stock_reservation_reference_type CHECK (
        char_length(reference_type) <= 40 AND reference_type ~ '^[A-Z][A-Z0-9_]*$'
    ),
    CONSTRAINT ck_catalog_stock_reservation_status CHECK (
        status IN ('RESERVED', 'CONSUMED', 'RELEASED')
    ),
    CONSTRAINT ck_catalog_stock_reservation_state CHECK (
        (status = 'RESERVED' AND consumed_at IS NULL AND released_at IS NULL)
        OR (status = 'CONSUMED' AND consumed_at IS NOT NULL AND released_at IS NULL AND consumed_at >= created_at)
        OR (status = 'RELEASED' AND released_at IS NOT NULL AND consumed_at IS NULL AND released_at >= created_at)
    )
);

CREATE INDEX ix_catalog_stock_reservation_status_created
    ON catalog.stock_reservation (status, created_at, id);

CREATE TABLE catalog.stock_reservation_item (
    id UUID NOT NULL,
    reservation_id UUID NOT NULL,
    product_variant_id UUID NOT NULL,
    quantity BIGINT NOT NULL,
    CONSTRAINT pk_catalog_stock_reservation_item PRIMARY KEY (id),
    CONSTRAINT fk_catalog_stock_reservation_item_reservation
        FOREIGN KEY (reservation_id) REFERENCES catalog.stock_reservation (id) ON DELETE CASCADE,
    CONSTRAINT fk_catalog_stock_reservation_item_variant
        FOREIGN KEY (product_variant_id) REFERENCES catalog.product_variant (id) ON DELETE RESTRICT,
    CONSTRAINT uk_catalog_stock_reservation_item_variant UNIQUE (reservation_id, product_variant_id),
    CONSTRAINT ck_catalog_stock_reservation_item_quantity CHECK (quantity > 0)
);

CREATE INDEX ix_catalog_stock_reservation_item_variant
    ON catalog.stock_reservation_item (product_variant_id, reservation_id);

CREATE TABLE catalog.stock_movement (
    id UUID NOT NULL,
    product_variant_id UUID NOT NULL,
    type VARCHAR(32) NOT NULL,
    quantity BIGINT NOT NULL,
    previous_quantity BIGINT NOT NULL,
    new_quantity BIGINT NOT NULL,
    previous_reserved_quantity BIGINT NOT NULL,
    new_reserved_quantity BIGINT NOT NULL,
    reference_type VARCHAR(64),
    reference_id UUID,
    reason VARCHAR(500),
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_catalog_stock_movement PRIMARY KEY (id),
    CONSTRAINT fk_catalog_stock_movement_variant
        FOREIGN KEY (product_variant_id) REFERENCES catalog.product_variant (id) ON DELETE RESTRICT,
    CONSTRAINT ck_catalog_stock_movement_type CHECK (type IN (
        'ENTRY', 'ONLINE_SALE', 'COUNTER_SALE', 'RETURN', 'DAMAGE',
        'ADJUSTMENT', 'RESERVATION', 'RESERVATION_RELEASE'
    )),
    CONSTRAINT ck_catalog_stock_movement_quantity CHECK (quantity > 0),
    CONSTRAINT ck_catalog_stock_movement_snapshots CHECK (
        previous_quantity >= 0 AND new_quantity >= 0
        AND previous_reserved_quantity >= 0 AND new_reserved_quantity >= 0
        AND previous_reserved_quantity <= previous_quantity
        AND new_reserved_quantity <= new_quantity
    ),
    CONSTRAINT ck_catalog_stock_movement_reference_pair CHECK (
        (reference_type IS NULL) = (reference_id IS NULL)
        AND (reference_type IS NULL OR (
            char_length(reference_type) <= 40 AND reference_type ~ '^[A-Z][A-Z0-9_]*$'
        ))
    ),
    CONSTRAINT ck_catalog_stock_movement_reason CHECK (
        reason IS NULL OR (reason = btrim(reason) AND char_length(reason) BETWEEN 1 AND 500)
    ),
    CONSTRAINT ck_catalog_stock_movement_semantics CHECK (
        (type = 'ENTRY'
            AND new_quantity - previous_quantity = quantity
            AND new_reserved_quantity = previous_reserved_quantity)
        OR (type = 'RETURN' AND reference_id IS NOT NULL AND reason IS NOT NULL
            AND new_quantity - previous_quantity = quantity
            AND new_reserved_quantity = previous_reserved_quantity)
        OR (type = 'DAMAGE' AND reason IS NOT NULL
            AND previous_quantity - new_quantity = quantity
            AND new_reserved_quantity = previous_reserved_quantity)
        OR (type = 'ADJUSTMENT' AND reason IS NOT NULL
            AND abs(new_quantity - previous_quantity) = quantity
            AND new_reserved_quantity = previous_reserved_quantity)
        OR (type = 'RESERVATION' AND reference_id IS NOT NULL
            AND new_quantity = previous_quantity
            AND new_reserved_quantity - previous_reserved_quantity = quantity)
        OR (type = 'RESERVATION_RELEASE' AND reference_id IS NOT NULL
            AND new_quantity = previous_quantity
            AND previous_reserved_quantity - new_reserved_quantity = quantity)
        OR (type = 'ONLINE_SALE' AND reference_id IS NOT NULL
            AND previous_quantity - new_quantity = quantity
            AND previous_reserved_quantity - new_reserved_quantity = quantity)
        OR (type = 'COUNTER_SALE' AND reference_id IS NOT NULL
            AND previous_quantity - new_quantity = quantity
            AND new_reserved_quantity = previous_reserved_quantity)
    )
);

CREATE INDEX ix_catalog_stock_movement_variant_date
    ON catalog.stock_movement (product_variant_id, created_at DESC, id);

CREATE INDEX ix_catalog_stock_movement_reference
    ON catalog.stock_movement (reference_type, reference_id, created_at DESC)
    WHERE reference_id IS NOT NULL;

CREATE INDEX ix_catalog_stock_movement_date
    ON catalog.stock_movement (created_at DESC, id);

CREATE FUNCTION catalog.reject_stock_movement_mutation()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    RAISE EXCEPTION 'catalog.stock_movement is append-only' USING ERRCODE = '55000';
END;
$$;

CREATE TRIGGER tr_catalog_stock_movement_append_only
BEFORE UPDATE OR DELETE ON catalog.stock_movement
FOR EACH ROW EXECUTE FUNCTION catalog.reject_stock_movement_mutation();

CREATE SEQUENCE catalog.label_code_seq
    AS BIGINT
    START WITH 1
    INCREMENT BY 1
    MINVALUE 1
    MAXVALUE 99999999
    NO CYCLE
    CACHE 20;

CREATE TABLE catalog.label (
    id UUID NOT NULL,
    product_variant_id UUID NOT NULL,
    code VARCHAR(11) NOT NULL,
    barcode VARCHAR(128) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_catalog_label PRIMARY KEY (id),
    CONSTRAINT fk_catalog_label_variant
        FOREIGN KEY (product_variant_id) REFERENCES catalog.product_variant (id) ON DELETE RESTRICT,
    CONSTRAINT uk_label_variant UNIQUE (product_variant_id),
    CONSTRAINT uk_label_code UNIQUE (code),
    CONSTRAINT uk_label_barcode UNIQUE (barcode),
    CONSTRAINT ck_catalog_label_code CHECK (code ~ '^SF-[0-9]{8}$'),
    CONSTRAINT ck_catalog_label_barcode CHECK (barcode ~ '^[A-Z0-9._-]+$')
);

CREATE INDEX ix_catalog_label_active_code
    ON catalog.label (active, code);

COMMENT ON COLUMN catalog.stock.product_variant_id IS
    'Variant id owned by Catalog; one stock aggregate per variant';

COMMENT ON COLUMN catalog.stock_movement.created_by IS
    'Identity actor id kept without a cross-module foreign key';

