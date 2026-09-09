ALTER TABLE catalog.category
    ADD COLUMN image_url VARCHAR(2048),
    ADD COLUMN image_alt VARCHAR(180);

ALTER TABLE catalog.category
    ADD CONSTRAINT ck_catalog_category_image_accessibility
        CHECK ((image_url IS NULL AND image_alt IS NULL)
            OR (image_url IS NOT NULL AND image_alt IS NOT NULL AND length(btrim(image_alt)) > 0));
