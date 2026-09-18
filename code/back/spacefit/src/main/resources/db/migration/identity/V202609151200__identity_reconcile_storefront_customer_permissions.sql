-- Reconcile roles created before newer storefront permissions existed.
INSERT INTO identity.role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM identity.role role
JOIN identity.permission permission ON permission.code IN (
    'CATALOG_READ',
    'CUSTOMER_READ_OWN',
    'CUSTOMER_UPDATE_OWN',
    'ADDRESS_MANAGE_OWN',
    'CART_MANAGE_OWN',
    'FAVORITE_MANAGE_OWN',
    'ORDER_CREATE',
    'ORDER_READ_OWN',
    'ORDER_CANCEL_OWN'
)
WHERE role.code = 'CUSTOMER'
ON CONFLICT (role_id, permission_id) DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM identity.role role
CROSS JOIN identity.permission permission
WHERE role.code = 'OWNER'
ON CONFLICT (role_id, permission_id) DO NOTHING;

-- Spring Security serializes authorities into the session. Existing sessions
-- must authenticate again to receive the reconciled permission set.
DELETE FROM identity.spring_session;
