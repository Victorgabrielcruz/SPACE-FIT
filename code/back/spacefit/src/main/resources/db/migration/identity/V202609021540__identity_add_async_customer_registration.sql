ALTER TABLE identity.app_user
    ADD COLUMN customer_registration_status VARCHAR(24) NOT NULL DEFAULT 'NOT_APPLICABLE',
    ADD COLUMN customer_id UUID NULL;

UPDATE identity.app_user user_record
SET customer_registration_status = 'ACTIVE'
WHERE EXISTS (
    SELECT 1
    FROM identity.user_role user_role
    JOIN identity.role role_record ON role_record.id = user_role.role_id
    WHERE user_role.user_id = user_record.id
      AND role_record.code = 'CUSTOMER'
);

DO $$
BEGIN
    IF to_regclass('customer.customer') IS NOT NULL THEN
        EXECUTE '
            UPDATE identity.app_user user_record
            SET customer_id = customer_record.id
            FROM customer.customer customer_record
            WHERE customer_record.user_id = user_record.id
              AND user_record.customer_registration_status = ''ACTIVE''
        ';
    END IF;
END
$$;

ALTER TABLE identity.app_user
    ADD CONSTRAINT ck_identity_customer_registration_status
        CHECK (customer_registration_status IN ('NOT_APPLICABLE', 'PENDING', 'ACTIVE', 'FAILED')),
    ADD CONSTRAINT ck_identity_customer_registration_active
        CHECK (customer_registration_status NOT IN ('PENDING', 'FAILED') OR active = FALSE),
    ADD CONSTRAINT ck_identity_customer_id_status
        CHECK (customer_id IS NULL OR customer_registration_status = 'ACTIVE');

CREATE UNIQUE INDEX uk_identity_app_user_customer_id
    ON identity.app_user (customer_id)
    WHERE customer_id IS NOT NULL;
