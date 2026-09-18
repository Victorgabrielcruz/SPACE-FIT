CREATE SCHEMA IF NOT EXISTS favorites;

CREATE TABLE favorites.favorite (
    id UUID NOT NULL,
    customer_id UUID NOT NULL,
    product_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_favorites_favorite PRIMARY KEY (id),
    CONSTRAINT uk_favorites_customer_product UNIQUE (customer_id, product_id)
);

CREATE INDEX ix_favorites_customer_created
    ON favorites.favorite (customer_id, created_at DESC, id);

CREATE INDEX ix_favorites_product
    ON favorites.favorite (product_id, customer_id);

COMMENT ON COLUMN favorites.favorite.customer_id IS
    'External Customer id; intentionally has no cross-module foreign key';

COMMENT ON COLUMN favorites.favorite.product_id IS
    'External Catalog product id; intentionally has no cross-module foreign key';
