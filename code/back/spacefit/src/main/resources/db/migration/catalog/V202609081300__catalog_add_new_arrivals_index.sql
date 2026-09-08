CREATE INDEX ix_catalog_product_active_created_at
    ON catalog.product (created_at DESC, id ASC)
    WHERE active = TRUE;

COMMENT ON INDEX catalog.ix_catalog_product_active_created_at IS
    'Supports bounded public new-arrivals selection ordered by creation time and id';
