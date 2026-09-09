-- Deleting a variant or its product removes catalog-owned operational data.
-- The append-only guarantee for movements remains in force for direct changes.
ALTER TABLE catalog.stock_reservation_item
    DROP CONSTRAINT fk_catalog_stock_reservation_item_variant;

ALTER TABLE catalog.stock_reservation_item
    ADD CONSTRAINT fk_catalog_stock_reservation_item_variant
    FOREIGN KEY (product_variant_id) REFERENCES catalog.product_variant (id) ON DELETE CASCADE;

ALTER TABLE catalog.stock_movement
    DROP CONSTRAINT fk_catalog_stock_movement_variant;

ALTER TABLE catalog.stock_movement
    ADD CONSTRAINT fk_catalog_stock_movement_variant
    FOREIGN KEY (product_variant_id) REFERENCES catalog.product_variant (id) ON DELETE CASCADE;

ALTER TABLE catalog.label
    DROP CONSTRAINT fk_catalog_label_variant;

ALTER TABLE catalog.label
    ADD CONSTRAINT fk_catalog_label_variant
    FOREIGN KEY (product_variant_id) REFERENCES catalog.product_variant (id) ON DELETE CASCADE;

CREATE OR REPLACE FUNCTION catalog.reject_stock_movement_mutation()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF TG_OP = 'DELETE'
            AND current_setting('catalog.allow_stock_movement_delete', true) = 'on' THEN
        RETURN OLD;
    END IF;
    RAISE EXCEPTION 'catalog.stock_movement is append-only' USING ERRCODE = '55000';
END;
$$;

CREATE OR REPLACE FUNCTION catalog.allow_variant_dependency_deletion()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    PERFORM set_config('catalog.allow_stock_movement_delete', 'on', true);
    RETURN OLD;
END;
$$;

CREATE TRIGGER tr_catalog_product_variant_delete_dependencies
BEFORE DELETE ON catalog.product_variant
FOR EACH ROW EXECUTE FUNCTION catalog.allow_variant_dependency_deletion();

CREATE OR REPLACE FUNCTION catalog.remove_empty_stock_reservations()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    DELETE FROM catalog.stock_reservation reservation
    WHERE NOT EXISTS (
        SELECT 1
        FROM catalog.stock_reservation_item item
        WHERE item.reservation_id = reservation.id
    );
    RETURN NULL;
END;
$$;

CREATE TRIGGER tr_catalog_stock_reservation_item_cleanup
AFTER DELETE ON catalog.stock_reservation_item
FOR EACH STATEMENT EXECUTE FUNCTION catalog.remove_empty_stock_reservations();
