ALTER TABLE catalog.stock DROP CONSTRAINT fk_catalog_stock_variant;

ALTER TABLE catalog.stock
    ADD CONSTRAINT fk_catalog_stock_variant
    FOREIGN KEY (product_variant_id) REFERENCES catalog.product_variant (id) ON DELETE CASCADE;
