-- Keep the historical amount and delivery fee on prior Orders. New checkouts
-- retain the response/column for compatibility but must persist a zero fee.
ALTER TABLE orders.checkout_order
    ADD COLUMN legacy_delivery_fee BOOLEAN NOT NULL DEFAULT false;

UPDATE orders.checkout_order SET legacy_delivery_fee = true
WHERE delivery_fee > 0;

ALTER TABLE orders.checkout_order
    ADD CONSTRAINT ck_checkout_new_delivery_finance
    CHECK (legacy_delivery_fee OR delivery_fee = 0);
