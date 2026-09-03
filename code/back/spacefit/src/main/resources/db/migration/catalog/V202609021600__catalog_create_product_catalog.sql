CREATE SCHEMA IF NOT EXISTS catalog;

COMMENT ON SCHEMA catalog IS
    'Catalog-owned categories, products, variants, images, inventory and labels';

CREATE TABLE catalog.category (
    id UUID NOT NULL,
    name VARCHAR(120) NOT NULL,
    normalized_name VARCHAR(120) NOT NULL,
    description VARCHAR(500),
    parent_id UUID,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_catalog_category PRIMARY KEY (id),
    CONSTRAINT fk_catalog_category_parent
        FOREIGN KEY (parent_id) REFERENCES catalog.category (id) ON DELETE RESTRICT,
    CONSTRAINT ck_catalog_category_not_own_parent CHECK (parent_id IS NULL OR parent_id <> id),
    CONSTRAINT ck_catalog_category_name CHECK (
        name = btrim(name) AND char_length(name) BETWEEN 1 AND 120
    ),
    CONSTRAINT ck_catalog_category_normalized_name CHECK (
        normalized_name = lower(normalized_name)
        AND normalized_name = btrim(normalized_name)
        AND char_length(normalized_name) BETWEEN 1 AND 120
    ),
    CONSTRAINT ck_catalog_category_description CHECK (
        description IS NULL OR (description = btrim(description) AND char_length(description) BETWEEN 1 AND 500)
    ),
    CONSTRAINT ck_catalog_category_timestamps CHECK (updated_at >= created_at)
);

CREATE UNIQUE INDEX uk_category_root_name
    ON catalog.category (normalized_name)
    WHERE parent_id IS NULL;

CREATE UNIQUE INDEX uk_category_parent_name
    ON catalog.category (parent_id, normalized_name)
    WHERE parent_id IS NOT NULL;

CREATE INDEX ix_catalog_category_parent_active
    ON catalog.category (parent_id, active, normalized_name);

CREATE FUNCTION catalog.reject_category_cycle()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF NEW.parent_id IS NULL THEN
        RETURN NEW;
    END IF;

    IF EXISTS (
        WITH RECURSIVE ancestors AS (
            SELECT c.id, c.parent_id
            FROM catalog.category c
            WHERE c.id = NEW.parent_id
            UNION ALL
            SELECT c.id, c.parent_id
            FROM catalog.category c
            JOIN ancestors a ON c.id = a.parent_id
        )
        SELECT 1 FROM ancestors WHERE id = NEW.id
    ) THEN
        RAISE EXCEPTION 'catalog.category hierarchy cannot contain cycles'
            USING ERRCODE = '23514', CONSTRAINT = 'ck_catalog_category_acyclic';
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER tr_catalog_category_acyclic
BEFORE INSERT OR UPDATE OF parent_id ON catalog.category
FOR EACH ROW EXECUTE FUNCTION catalog.reject_category_cycle();

CREATE TABLE catalog.product (
    id UUID NOT NULL,
    category_id UUID NOT NULL,
    name VARCHAR(180) NOT NULL,
    description VARCHAR(10000),
    brand VARCHAR(120),
    price NUMERIC(19,2) NOT NULL,
    promotional_price NUMERIC(19,2),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    featured BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT pk_catalog_product PRIMARY KEY (id),
    CONSTRAINT fk_catalog_product_category
        FOREIGN KEY (category_id) REFERENCES catalog.category (id) ON DELETE RESTRICT,
    CONSTRAINT ck_catalog_product_name CHECK (
        name = btrim(name) AND char_length(name) BETWEEN 1 AND 180
    ),
    CONSTRAINT ck_catalog_product_description CHECK (
        description IS NULL OR (description = btrim(description) AND char_length(description) BETWEEN 1 AND 10000)
    ),
    CONSTRAINT ck_catalog_product_brand CHECK (
        brand IS NULL OR (brand = btrim(brand) AND char_length(brand) BETWEEN 1 AND 120)
    ),
    CONSTRAINT ck_catalog_product_price CHECK (price >= 0),
    CONSTRAINT ck_catalog_product_promotional_price CHECK (
        promotional_price IS NULL OR (promotional_price >= 0 AND promotional_price <= price)
    ),
    CONSTRAINT ck_catalog_product_timestamps CHECK (updated_at >= created_at),
    CONSTRAINT ck_catalog_product_version CHECK (version >= 0)
);

CREATE INDEX ix_catalog_product_public_search
    ON catalog.product (active, featured, category_id, lower(name), id);

CREATE INDEX ix_catalog_product_category
    ON catalog.product (category_id, active, id);

CREATE TABLE catalog.product_variant (
    id UUID NOT NULL,
    product_id UUID NOT NULL,
    sku VARCHAR(64) NOT NULL,
    color VARCHAR(80) NOT NULL,
    size VARCHAR(40) NOT NULL,
    barcode VARCHAR(128),
    cost NUMERIC(19,2) NOT NULL,
    price NUMERIC(19,2),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT pk_catalog_product_variant PRIMARY KEY (id),
    CONSTRAINT fk_catalog_product_variant_product
        FOREIGN KEY (product_id) REFERENCES catalog.product (id) ON DELETE CASCADE,
    CONSTRAINT uk_product_variant_sku UNIQUE (sku),
    CONSTRAINT uk_product_variant_barcode UNIQUE (barcode),
    CONSTRAINT ck_catalog_product_variant_sku CHECK (sku ~ '^[A-Z0-9][A-Z0-9._-]*$'),
    CONSTRAINT ck_catalog_product_variant_color CHECK (
        color = btrim(color) AND char_length(color) BETWEEN 1 AND 80
    ),
    CONSTRAINT ck_catalog_product_variant_size CHECK (
        size = btrim(size) AND char_length(size) BETWEEN 1 AND 40
    ),
    CONSTRAINT ck_catalog_product_variant_barcode CHECK (
        barcode IS NULL OR barcode ~ '^[A-Z0-9._-]+$'
    ),
    CONSTRAINT ck_catalog_product_variant_cost CHECK (cost >= 0),
    CONSTRAINT ck_catalog_product_variant_price CHECK (price IS NULL OR price >= 0),
    CONSTRAINT ck_catalog_product_variant_version CHECK (version >= 0)
);

CREATE INDEX ix_catalog_product_variant_product_active
    ON catalog.product_variant (product_id, active, id);

CREATE TABLE catalog.product_image (
    id UUID NOT NULL,
    product_id UUID NOT NULL,
    url VARCHAR(2048) NOT NULL,
    position INTEGER NOT NULL,
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_catalog_product_image PRIMARY KEY (id),
    CONSTRAINT fk_catalog_product_image_product
        FOREIGN KEY (product_id) REFERENCES catalog.product (id) ON DELETE CASCADE,
    CONSTRAINT uk_product_image_position UNIQUE (product_id, position)
        DEFERRABLE INITIALLY DEFERRED,
    CONSTRAINT ck_catalog_product_image_url CHECK (
        url = btrim(url)
        AND char_length(url) BETWEEN 1 AND 2048
        AND url ~* '^https?://[^[:space:]]+$'
    ),
    CONSTRAINT ck_catalog_product_image_position CHECK (position >= 0)
);

CREATE FUNCTION catalog.enforce_one_primary_product_image()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM catalog.product_image
        WHERE product_id = NEW.product_id AND is_primary = TRUE
        GROUP BY product_id
        HAVING count(*) > 1
    ) THEN
        RAISE EXCEPTION 'a product can have at most one primary image'
            USING ERRCODE = '23505', CONSTRAINT = 'uk_product_image_primary';
    END IF;
    RETURN NULL;
END;
$$;

CREATE CONSTRAINT TRIGGER tr_catalog_product_image_one_primary
AFTER INSERT OR UPDATE OF product_id, is_primary ON catalog.product_image
DEFERRABLE INITIALLY DEFERRED
FOR EACH ROW EXECUTE FUNCTION catalog.enforce_one_primary_product_image();

CREATE INDEX ix_catalog_product_image_primary
    ON catalog.product_image (product_id)
    WHERE is_primary = TRUE;

CREATE INDEX ix_catalog_product_image_order
    ON catalog.product_image (product_id, position, id);
