-- New causes are additive. Historical RETURN rows remain unchanged and readable.
ALTER TABLE catalog.stock_movement ADD COLUMN original_movement_id UUID
    REFERENCES catalog.stock_movement(id) ON DELETE RESTRICT;
-- Provenance marker separates existing rows from effects created under this contract.
ALTER TABLE catalog.stock_movement ADD COLUMN causal_effect BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE catalog.stock_movement DROP CONSTRAINT ck_catalog_stock_movement_type;
ALTER TABLE catalog.stock_movement ADD CONSTRAINT ck_catalog_stock_movement_type CHECK (type IN (
    'ENTRY','ONLINE_SALE','COUNTER_SALE','RETURN','MANUAL_EXIT','DAMAGE',
    'ADJUSTMENT','RESERVATION','RESERVATION_RELEASE','ONLINE_SALE_REVERSAL','EXCHANGE_FULFILLMENT'
));
ALTER TABLE catalog.stock_movement DROP CONSTRAINT ck_catalog_stock_movement_semantics;
ALTER TABLE catalog.stock_movement ADD CONSTRAINT ck_catalog_stock_movement_semantics CHECK (
    (type='ENTRY' AND reference_id IS NULL AND new_quantity-previous_quantity=quantity
        AND new_reserved_quantity=previous_reserved_quantity)
    OR (type='RETURN' AND reference_id IS NOT NULL AND reason IS NOT NULL
        AND new_quantity-previous_quantity=quantity AND new_reserved_quantity=previous_reserved_quantity)
    OR (type IN ('MANUAL_EXIT','DAMAGE') AND reference_id IS NULL AND reason IS NOT NULL
        AND previous_quantity-new_quantity=quantity AND new_reserved_quantity=previous_reserved_quantity)
    OR (type='ADJUSTMENT' AND reason IS NOT NULL AND reference_id IS NULL
        AND abs(new_quantity-previous_quantity)=quantity AND new_reserved_quantity=previous_reserved_quantity)
    OR (type='RESERVATION' AND reference_id IS NOT NULL AND reason IS NULL
        AND new_quantity=previous_quantity AND new_reserved_quantity-previous_reserved_quantity=quantity)
    OR (type='RESERVATION_RELEASE' AND reference_id IS NOT NULL AND reason IS NULL
        AND new_quantity=previous_quantity AND previous_reserved_quantity-new_reserved_quantity=quantity)
    OR (type IN ('ONLINE_SALE','EXCHANGE_FULFILLMENT') AND reference_id IS NOT NULL AND reason IS NULL
        AND previous_quantity-new_quantity=quantity AND previous_reserved_quantity-new_reserved_quantity=quantity)
    OR (type='COUNTER_SALE' AND reference_id IS NOT NULL AND reason IS NULL
        AND previous_quantity-new_quantity=quantity AND new_reserved_quantity=previous_reserved_quantity)
    OR (type='ONLINE_SALE_REVERSAL' AND reference_type='CANCELLATION' AND reference_id IS NOT NULL
        AND reason IS NULL AND new_quantity-previous_quantity=quantity
        AND new_reserved_quantity=previous_reserved_quantity)
);
ALTER TABLE catalog.stock_movement ADD CONSTRAINT ck_stock_original_movement CHECK (
    (type='ONLINE_SALE_REVERSAL')=(original_movement_id IS NOT NULL) AND id IS DISTINCT FROM original_movement_id
);
ALTER TABLE catalog.stock_movement ADD CONSTRAINT ck_stock_exchange_cause CHECK (
    type<>'EXCHANGE_FULFILLMENT' OR reference_type='EXCHANGE'
);

-- Applies only to new RETURN inserts: never rewrite/reinterpret the historical ledger.
CREATE FUNCTION catalog.validate_new_causal_movement() RETURNS TRIGGER LANGUAGE plpgsql AS $$
BEGIN
    NEW.causal_effect := NEW.type IN ('RETURN','ONLINE_SALE_REVERSAL','EXCHANGE_FULFILLMENT');
    IF NEW.type='RETURN' AND NEW.reference_type IS DISTINCT FROM 'RETURN_ITEM' THEN
        RAISE EXCEPTION 'RETURN requires its authorized physical ReturnItem cause' USING ERRCODE='23514';
    END IF;
    IF NEW.type='ONLINE_SALE_REVERSAL' AND NOT EXISTS (
        SELECT 1 FROM catalog.stock_movement original WHERE original.id=NEW.original_movement_id
        AND original.type='ONLINE_SALE' AND original.product_variant_id=NEW.product_variant_id
        AND original.quantity=NEW.quantity
    ) THEN
        RAISE EXCEPTION 'Reversal must match the original online sale and variant' USING ERRCODE='23514';
    END IF;
    RETURN NEW;
END;
$$;
CREATE TRIGGER tr_stock_causal_insert BEFORE INSERT ON catalog.stock_movement
    FOR EACH ROW EXECUTE FUNCTION catalog.validate_new_causal_movement();
CREATE UNIQUE INDEX uk_stock_reversed_original ON catalog.stock_movement(original_movement_id)
    WHERE original_movement_id IS NOT NULL;
CREATE UNIQUE INDEX uk_stock_new_effect_cause ON catalog.stock_movement(type,reference_type,reference_id,product_variant_id)
    WHERE causal_effect;
