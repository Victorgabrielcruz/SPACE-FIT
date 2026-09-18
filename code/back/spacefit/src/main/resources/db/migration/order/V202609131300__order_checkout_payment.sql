CREATE SCHEMA orders;

CREATE SEQUENCE orders.order_number_seq START WITH 1;

CREATE TABLE orders.checkout_order (
    id UUID PRIMARY KEY,
    request_id UUID NOT NULL,
    request_fingerprint CHAR(64) NOT NULL,
    order_number VARCHAR(32) NOT NULL UNIQUE,
    customer_id UUID NOT NULL,
    cart_id UUID NOT NULL UNIQUE,
    cart_version BIGINT NOT NULL,
    payment_id UUID NOT NULL UNIQUE,
    reservation_id UUID NOT NULL UNIQUE,
    fulfillment_type VARCHAR(16) NOT NULL,
    address_snapshot JSONB,
    status VARCHAR(24) NOT NULL,
    subtotal NUMERIC(19, 2) NOT NULL,
    delivery_fee NUMERIC(19, 2) NOT NULL,
    total NUMERIC(19, 2) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_checkout_request UNIQUE (customer_id, request_id),
    CONSTRAINT ck_checkout_cart_version CHECK (cart_version >= 0),
    CONSTRAINT ck_checkout_fulfillment CHECK (
        (fulfillment_type = 'PICKUP' AND address_snapshot IS NULL AND delivery_fee = 0)
        OR (fulfillment_type = 'DELIVERY' AND address_snapshot IS NOT NULL)
    ),
    CONSTRAINT ck_checkout_status CHECK (status = 'PENDING_PAYMENT'),
    CONSTRAINT ck_checkout_amount CHECK (subtotal >= 0 AND delivery_fee >= 0
        AND total > 0 AND total = subtotal + delivery_fee)
);

CREATE TABLE orders.checkout_order_item (
    order_id UUID NOT NULL REFERENCES orders.checkout_order(id) ON DELETE CASCADE,
    cart_item_id UUID NOT NULL,
    product_variant_id UUID NOT NULL,
    product_id UUID NOT NULL,
    product_name VARCHAR(255) NOT NULL,
    sku VARCHAR(100) NOT NULL,
    quantity BIGINT NOT NULL,
    unit_price NUMERIC(19, 2) NOT NULL,
    unit_cost NUMERIC(19, 2) NOT NULL,
    line_total NUMERIC(19, 2) NOT NULL,
    PRIMARY KEY (order_id, cart_item_id),
    CONSTRAINT uk_checkout_order_variant UNIQUE (order_id, product_variant_id),
    CONSTRAINT ck_checkout_item_amount CHECK (quantity > 0 AND unit_price >= 0
        AND unit_cost >= 0 AND line_total = quantity * unit_price),
    CONSTRAINT ck_checkout_item_names CHECK (btrim(product_name) <> '' AND btrim(sku) <> '')
);
