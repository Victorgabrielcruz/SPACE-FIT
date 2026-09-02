INSERT INTO identity.role (id, code, description, active) VALUES
    ('10000000-0000-0000-0000-000000000001', 'CUSTOMER', 'Authenticated storefront customer', TRUE),
    ('10000000-0000-0000-0000-000000000002', 'OWNER', 'Business owner with all implemented permissions', TRUE),
    ('10000000-0000-0000-0000-000000000003', 'EMPLOYEE', 'Reserved employee role for future activation', FALSE),
    ('10000000-0000-0000-0000-000000000004', 'MANAGER', 'Reserved manager role for future activation', FALSE)
ON CONFLICT (code) DO NOTHING;

INSERT INTO identity.permission (id, code, description) VALUES
    ('20000000-0000-0000-0000-000000000001', 'CATALOG_READ', 'Read the public catalog'),
    ('20000000-0000-0000-0000-000000000002', 'CATEGORY_CREATE', 'Create categories'),
    ('20000000-0000-0000-0000-000000000003', 'CATEGORY_UPDATE', 'Update categories'),
    ('20000000-0000-0000-0000-000000000004', 'CATEGORY_ACTIVATE', 'Activate categories'),
    ('20000000-0000-0000-0000-000000000005', 'CATEGORY_DEACTIVATE', 'Deactivate categories'),
    ('20000000-0000-0000-0000-000000000006', 'PRODUCT_CREATE', 'Create products'),
    ('20000000-0000-0000-0000-000000000007', 'PRODUCT_UPDATE', 'Update products'),
    ('20000000-0000-0000-0000-000000000008', 'PRODUCT_ACTIVATE', 'Activate products'),
    ('20000000-0000-0000-0000-000000000009', 'PRODUCT_DEACTIVATE', 'Deactivate products'),
    ('20000000-0000-0000-0000-000000000010', 'VARIANT_MANAGE', 'Manage product variants'),
    ('20000000-0000-0000-0000-000000000011', 'IMAGE_MANAGE', 'Manage product images'),
    ('20000000-0000-0000-0000-000000000012', 'LABEL_MANAGE', 'Manage product labels'),
    ('20000000-0000-0000-0000-000000000013', 'STOCK_READ', 'Read stock balances'),
    ('20000000-0000-0000-0000-000000000014', 'STOCK_ENTRY', 'Register stock entries'),
    ('20000000-0000-0000-0000-000000000015', 'STOCK_EXIT', 'Register stock exits'),
    ('20000000-0000-0000-0000-000000000016', 'STOCK_ADJUST', 'Adjust stock balances'),
    ('20000000-0000-0000-0000-000000000017', 'STOCK_MOVEMENT_READ', 'Read stock movements'),
    ('20000000-0000-0000-0000-000000000018', 'CUSTOMER_READ_OWN', 'Read the authenticated customer profile'),
    ('20000000-0000-0000-0000-000000000019', 'CUSTOMER_UPDATE_OWN', 'Update the authenticated customer profile'),
    ('20000000-0000-0000-0000-000000000020', 'ADDRESS_MANAGE_OWN', 'Manage addresses owned by the customer'),
    ('20000000-0000-0000-0000-000000000021', 'CUSTOMER_READ_ALL', 'Read all customer profiles'),
    ('20000000-0000-0000-0000-000000000022', 'CART_MANAGE_OWN', 'Manage the authenticated customer cart'),
    ('20000000-0000-0000-0000-000000000023', 'ORDER_CREATE', 'Create customer orders'),
    ('20000000-0000-0000-0000-000000000024', 'ORDER_READ_OWN', 'Read orders owned by the customer'),
    ('20000000-0000-0000-0000-000000000025', 'ORDER_READ_ALL', 'Read all orders'),
    ('20000000-0000-0000-0000-000000000026', 'ORDER_UPDATE_STATUS', 'Update order status'),
    ('20000000-0000-0000-0000-000000000027', 'ORDER_CANCEL_OWN', 'Cancel an owned order'),
    ('20000000-0000-0000-0000-000000000028', 'ORDER_CANCEL', 'Cancel any order'),
    ('20000000-0000-0000-0000-000000000029', 'ORDER_PICKUP_VALIDATE', 'Validate pickup completion'),
    ('20000000-0000-0000-0000-000000000030', 'ORDER_MANUAL_COMPLETE', 'Complete an order manually'),
    ('20000000-0000-0000-0000-000000000031', 'SALE_CREATE', 'Create counter sales'),
    ('20000000-0000-0000-0000-000000000032', 'SALE_READ', 'Read counter sales'),
    ('20000000-0000-0000-0000-000000000033', 'PAYMENT_READ', 'Read payments'),
    ('20000000-0000-0000-0000-000000000034', 'PAYMENT_REFUND', 'Refund payments when the feature is enabled'),
    ('20000000-0000-0000-0000-000000000035', 'REPORT_READ', 'Read business reports'),
    ('20000000-0000-0000-0000-000000000036', 'USER_MANAGE', 'Manage users and their roles'),
    ('20000000-0000-0000-0000-000000000037', 'AUDIT_READ', 'Read administrative audit logs')
ON CONFLICT (code) DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM identity.role role
CROSS JOIN identity.permission permission
WHERE role.code = 'OWNER'
ON CONFLICT (role_id, permission_id) DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM identity.role role
JOIN identity.permission permission ON permission.code IN (
    'CATALOG_READ',
    'CUSTOMER_READ_OWN',
    'CUSTOMER_UPDATE_OWN',
    'ADDRESS_MANAGE_OWN',
    'CART_MANAGE_OWN',
    'ORDER_CREATE',
    'ORDER_READ_OWN'
)
WHERE role.code = 'CUSTOMER'
ON CONFLICT (role_id, permission_id) DO NOTHING;
