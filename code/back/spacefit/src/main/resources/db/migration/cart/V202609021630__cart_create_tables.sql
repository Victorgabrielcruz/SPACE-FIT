CREATE TABLE cart.cart (
    id UUID NOT NULL,
    customer_id UUID NOT NULL,
    status VARCHAR(16) NOT NULL,
    converted_order_id UUID,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT pk_cart_cart PRIMARY KEY (id),
    CONSTRAINT ck_cart_status CHECK (status IN ('ACTIVE', 'CONVERTED')),
    CONSTRAINT ck_cart_conversion_state CHECK (
        (status = 'ACTIVE' AND converted_order_id IS NULL)
        OR (status = 'CONVERTED' AND converted_order_id IS NOT NULL)
    ),
    CONSTRAINT ck_cart_version CHECK (version >= 0),
    CONSTRAINT ck_cart_timestamps CHECK (updated_at >= created_at)
);

CREATE UNIQUE INDEX uk_cart_active_customer
    ON cart.cart (customer_id)
    WHERE status = 'ACTIVE';

CREATE INDEX ix_cart_customer_status
    ON cart.cart (customer_id, status, updated_at DESC, id);

CREATE INDEX ix_cart_converted_order
    ON cart.cart (converted_order_id)
    WHERE converted_order_id IS NOT NULL;

CREATE TABLE cart.cart_item (
    id UUID NOT NULL,
    cart_id UUID NOT NULL,
    product_variant_id UUID NOT NULL,
    quantity INTEGER NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_cart_item PRIMARY KEY (id),
    CONSTRAINT fk_cart_item_cart
        FOREIGN KEY (cart_id) REFERENCES cart.cart (id) ON DELETE CASCADE,
    CONSTRAINT uk_cart_item_variant UNIQUE (cart_id, product_variant_id),
    CONSTRAINT ck_cart_item_quantity CHECK (quantity > 0),
    CONSTRAINT ck_cart_item_timestamps CHECK (updated_at >= created_at)
);

CREATE INDEX ix_cart_item_variant
    ON cart.cart_item (product_variant_id, cart_id);

COMMENT ON COLUMN cart.cart.customer_id IS
    'External Customer id; intentionally has no cross-module foreign key';

COMMENT ON COLUMN cart.cart.converted_order_id IS
    'External Order id; intentionally has no cross-module foreign key';

COMMENT ON COLUMN cart.cart_item.product_variant_id IS
    'External Catalog product variant id; intentionally has no cross-module foreign key';

COMMENT ON INDEX cart.uk_cart_active_customer IS
    'Database-level guarantee of at most one active cart per customer';
