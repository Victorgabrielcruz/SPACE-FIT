-- Additive history: preexisting Orders retain NULL instead of fabricated acceptance.
ALTER TABLE orders.checkout_order
    ADD COLUMN delivery_acceptance JSONB,
    ADD COLUMN delivery_acceptance_actor_id UUID,
    ADD COLUMN delivery_acceptance_correlation_id UUID,
    ADD CONSTRAINT ck_order_delivery_acceptance CHECK (
        (delivery_acceptance IS NULL AND delivery_acceptance_actor_id IS NULL
            AND delivery_acceptance_correlation_id IS NULL)
        OR (fulfillment_type = 'DELIVERY' AND delivery_acceptance IS NOT NULL
            AND delivery_acceptance_actor_id IS NOT NULL AND delivery_acceptance_correlation_id IS NOT NULL
            AND jsonb_typeof(delivery_acceptance) = 'object'
            AND delivery_acceptance ?& ARRAY['policyId', 'version', 'notice', 'provisional', 'acceptedAt']
            AND jsonb_typeof(delivery_acceptance->'policyId') = 'string'
            AND jsonb_typeof(delivery_acceptance->'version') = 'string'
            AND jsonb_typeof(delivery_acceptance->'notice') = 'string'
            AND jsonb_typeof(delivery_acceptance->'acceptedAt') = 'string'
            AND jsonb_typeof(delivery_acceptance->'provisional') = 'boolean'
            AND btrim(delivery_acceptance->>'policyId') <> ''
            AND btrim(delivery_acceptance->>'version') <> ''
            AND btrim(delivery_acceptance->>'notice') <> ''
            AND btrim(delivery_acceptance->>'acceptedAt') <> '')
    );

CREATE FUNCTION orders.protect_delivery_acceptance() RETURNS TRIGGER LANGUAGE plpgsql AS $$
BEGIN
    IF TG_OP = 'INSERT' THEN
        IF NEW.fulfillment_type = 'DELIVERY' AND NEW.delivery_acceptance IS NULL THEN
            RAISE EXCEPTION 'New DELIVERY requires acceptance' USING ERRCODE = '23514';
        END IF;
        RETURN NEW;
    END IF;
    IF TG_OP = 'DELETE' THEN
        IF OLD.delivery_acceptance IS NOT NULL THEN
            RAISE EXCEPTION 'Delivery acceptance history is immutable' USING ERRCODE = '55000';
        END IF;
        RETURN OLD;
    END IF;
    IF ROW(NEW.delivery_acceptance, NEW.delivery_acceptance_actor_id, NEW.delivery_acceptance_correlation_id,
            NEW.customer_id, NEW.fulfillment_type)
        IS DISTINCT FROM ROW(OLD.delivery_acceptance, OLD.delivery_acceptance_actor_id,
            OLD.delivery_acceptance_correlation_id, OLD.customer_id, OLD.fulfillment_type) THEN
        RAISE EXCEPTION 'Delivery acceptance history is immutable' USING ERRCODE = '55000';
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER tr_order_delivery_acceptance_immutable
    BEFORE INSERT OR UPDATE OR DELETE ON orders.checkout_order
    FOR EACH ROW EXECUTE FUNCTION orders.protect_delivery_acceptance();
