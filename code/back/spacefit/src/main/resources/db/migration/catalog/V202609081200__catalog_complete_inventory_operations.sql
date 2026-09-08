ALTER TABLE catalog.stock_movement
    DROP CONSTRAINT ck_catalog_stock_movement_type,
    DROP CONSTRAINT ck_catalog_stock_movement_semantics;

ALTER TABLE catalog.stock_movement
    ADD CONSTRAINT ck_catalog_stock_movement_type CHECK (type IN (
        'ENTRY', 'ONLINE_SALE', 'COUNTER_SALE', 'RETURN', 'MANUAL_EXIT', 'DAMAGE',
        'ADJUSTMENT', 'RESERVATION', 'RESERVATION_RELEASE'
    )),
    ADD CONSTRAINT ck_catalog_stock_movement_semantics CHECK (
        (type = 'ENTRY' AND reference_id IS NULL
            AND new_quantity - previous_quantity = quantity
            AND new_reserved_quantity = previous_reserved_quantity)
        OR (type = 'RETURN' AND reference_id IS NOT NULL AND reason IS NOT NULL
            AND new_quantity - previous_quantity = quantity
            AND new_reserved_quantity = previous_reserved_quantity)
        OR (type IN ('MANUAL_EXIT', 'DAMAGE') AND reference_id IS NULL AND reason IS NOT NULL
            AND previous_quantity - new_quantity = quantity
            AND new_reserved_quantity = previous_reserved_quantity)
        OR (type = 'ADJUSTMENT' AND reason IS NOT NULL AND reference_id IS NULL
            AND abs(new_quantity - previous_quantity) = quantity
            AND new_reserved_quantity = previous_reserved_quantity)
        OR (type = 'RESERVATION' AND reference_id IS NOT NULL AND reason IS NULL
            AND new_quantity = previous_quantity
            AND new_reserved_quantity - previous_reserved_quantity = quantity)
        OR (type = 'RESERVATION_RELEASE' AND reference_id IS NOT NULL AND reason IS NULL
            AND new_quantity = previous_quantity
            AND previous_reserved_quantity - new_reserved_quantity = quantity)
        OR (type = 'ONLINE_SALE' AND reference_id IS NOT NULL AND reason IS NULL
            AND previous_quantity - new_quantity = quantity
            AND previous_reserved_quantity - new_reserved_quantity = quantity)
        OR (type = 'COUNTER_SALE' AND reference_id IS NOT NULL AND reason IS NULL
            AND previous_quantity - new_quantity = quantity
            AND new_reserved_quantity = previous_reserved_quantity)
    );
