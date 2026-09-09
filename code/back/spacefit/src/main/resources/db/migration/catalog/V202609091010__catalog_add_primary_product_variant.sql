ALTER TABLE catalog.product_variant
    ADD COLUMN is_primary BOOLEAN NOT NULL DEFAULT FALSE;

WITH ranked_variants AS (
    SELECT id, row_number() OVER (PARTITION BY product_id ORDER BY id) AS position
    FROM catalog.product_variant
)
UPDATE catalog.product_variant variant
SET is_primary = TRUE
FROM ranked_variants ranked
WHERE variant.id = ranked.id
  AND ranked.position = 1;

CREATE UNIQUE INDEX uk_catalog_product_variant_primary
    ON catalog.product_variant (product_id)
    WHERE is_primary = TRUE;
