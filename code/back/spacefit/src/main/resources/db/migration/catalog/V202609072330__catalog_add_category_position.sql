ALTER TABLE catalog.category
    ADD COLUMN position INTEGER DEFAULT 0;

WITH ordered AS (
    SELECT id,
           row_number() OVER (PARTITION BY parent_id ORDER BY normalized_name, id) - 1 AS position
    FROM catalog.category
)
UPDATE catalog.category category
SET position = ordered.position
FROM ordered
WHERE category.id = ordered.id;

ALTER TABLE catalog.category
    ALTER COLUMN position SET NOT NULL;

ALTER TABLE catalog.category
    ADD CONSTRAINT ck_catalog_category_position CHECK (position >= 0);

CREATE INDEX ix_catalog_category_parent_position
    ON catalog.category (parent_id, position, id);
