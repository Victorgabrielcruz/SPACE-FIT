ALTER TABLE identity.permission DROP CONSTRAINT ck_identity_permission_code;

ALTER TABLE identity.permission
    ADD CONSTRAINT ck_identity_permission_code CHECK (code IN (
        'CATALOG_READ',
        'CATEGORY_CREATE', 'CATEGORY_UPDATE', 'CATEGORY_ACTIVATE', 'CATEGORY_DEACTIVATE', 'CATEGORY_DELETE',
        'PRODUCT_CREATE', 'PRODUCT_UPDATE', 'PRODUCT_ACTIVATE', 'PRODUCT_DEACTIVATE', 'PRODUCT_DELETE',
        'VARIANT_MANAGE', 'IMAGE_MANAGE', 'LABEL_MANAGE',
        'STOCK_READ', 'STOCK_ENTRY', 'STOCK_EXIT', 'STOCK_ADJUST', 'STOCK_MOVEMENT_READ',
        'CUSTOMER_READ_OWN', 'CUSTOMER_UPDATE_OWN', 'ADDRESS_MANAGE_OWN', 'CUSTOMER_READ_ALL',
        'CART_MANAGE_OWN',
        'ORDER_CREATE', 'ORDER_READ_OWN', 'ORDER_READ_ALL', 'ORDER_UPDATE_STATUS',
        'ORDER_CANCEL_OWN', 'ORDER_CANCEL', 'ORDER_PICKUP_VALIDATE', 'ORDER_MANUAL_COMPLETE',
        'SALE_CREATE', 'SALE_READ', 'PAYMENT_READ', 'PAYMENT_REFUND', 'REPORT_READ',
        'USER_MANAGE', 'AUDIT_READ'
    ));

INSERT INTO identity.permission (id, code, description) VALUES
    ('20000000-0000-0000-0000-000000000038', 'CATEGORY_DELETE', 'Delete empty categories'),
    ('20000000-0000-0000-0000-000000000039', 'PRODUCT_DELETE', 'Delete products without operational history')
ON CONFLICT (code) DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM identity.role role
JOIN identity.permission permission ON permission.code IN ('CATEGORY_DELETE', 'PRODUCT_DELETE')
WHERE role.code = 'OWNER'
ON CONFLICT (role_id, permission_id) DO NOTHING;
