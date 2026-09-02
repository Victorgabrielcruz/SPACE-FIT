CREATE TABLE identity.app_user (
    id UUID NOT NULL,
    email VARCHAR(320) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    failed_login_attempts INTEGER NOT NULL DEFAULT 0,
    locked_until TIMESTAMPTZ NULL,
    last_login_at TIMESTAMPTZ NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT pk_identity_app_user PRIMARY KEY (id),
    CONSTRAINT ck_identity_app_user_email_normalized
        CHECK (btrim(email) <> '' AND email = lower(btrim(email))),
    CONSTRAINT ck_identity_app_user_password_hash_not_blank
        CHECK (btrim(password_hash) <> ''),
    CONSTRAINT ck_identity_app_user_failed_attempts_nonnegative
        CHECK (failed_login_attempts >= 0),
    CONSTRAINT ck_identity_app_user_version_nonnegative
        CHECK (version >= 0),
    CONSTRAINT ck_identity_app_user_timestamps
        CHECK (updated_at >= created_at)
);

CREATE UNIQUE INDEX uk_identity_app_user_email_normalized
    ON identity.app_user (lower(email));
CREATE INDEX ix_identity_app_user_active_locked
    ON identity.app_user (active, locked_until);
CREATE INDEX ix_identity_app_user_created_at
    ON identity.app_user (created_at DESC);

CREATE TABLE identity.role (
    id UUID NOT NULL,
    code VARCHAR(40) NOT NULL,
    description VARCHAR(255) NOT NULL,
    active BOOLEAN NOT NULL,
    CONSTRAINT pk_identity_role PRIMARY KEY (id),
    CONSTRAINT uk_identity_role_code UNIQUE (code),
    CONSTRAINT ck_identity_role_code
        CHECK (code IN ('CUSTOMER', 'OWNER', 'EMPLOYEE', 'MANAGER')),
    CONSTRAINT ck_identity_role_description_not_blank
        CHECK (btrim(description) <> ''),
    CONSTRAINT ck_identity_role_reserved_inactive
        CHECK (code NOT IN ('EMPLOYEE', 'MANAGER') OR active = FALSE)
);

CREATE TABLE identity.permission (
    id UUID NOT NULL,
    code VARCHAR(80) NOT NULL,
    description VARCHAR(255) NOT NULL,
    CONSTRAINT pk_identity_permission PRIMARY KEY (id),
    CONSTRAINT uk_identity_permission_code UNIQUE (code),
    CONSTRAINT ck_identity_permission_code CHECK (code IN (
        'CATALOG_READ',
        'CATEGORY_CREATE', 'CATEGORY_UPDATE', 'CATEGORY_ACTIVATE', 'CATEGORY_DEACTIVATE',
        'PRODUCT_CREATE', 'PRODUCT_UPDATE', 'PRODUCT_ACTIVATE', 'PRODUCT_DEACTIVATE',
        'VARIANT_MANAGE', 'IMAGE_MANAGE', 'LABEL_MANAGE',
        'STOCK_READ', 'STOCK_ENTRY', 'STOCK_EXIT', 'STOCK_ADJUST', 'STOCK_MOVEMENT_READ',
        'CUSTOMER_READ_OWN', 'CUSTOMER_UPDATE_OWN', 'ADDRESS_MANAGE_OWN', 'CUSTOMER_READ_ALL',
        'CART_MANAGE_OWN',
        'ORDER_CREATE', 'ORDER_READ_OWN', 'ORDER_READ_ALL', 'ORDER_UPDATE_STATUS',
        'ORDER_CANCEL_OWN', 'ORDER_CANCEL', 'ORDER_PICKUP_VALIDATE', 'ORDER_MANUAL_COMPLETE',
        'SALE_CREATE', 'SALE_READ', 'PAYMENT_READ', 'PAYMENT_REFUND', 'REPORT_READ',
        'USER_MANAGE', 'AUDIT_READ'
    )),
    CONSTRAINT ck_identity_permission_description_not_blank
        CHECK (btrim(description) <> '')
);

CREATE TABLE identity.user_role (
    user_id UUID NOT NULL,
    role_id UUID NOT NULL,
    assigned_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    assigned_by UUID NULL,
    CONSTRAINT pk_identity_user_role PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_identity_user_role_user
        FOREIGN KEY (user_id) REFERENCES identity.app_user (id) ON DELETE RESTRICT,
    CONSTRAINT fk_identity_user_role_role
        FOREIGN KEY (role_id) REFERENCES identity.role (id) ON DELETE RESTRICT,
    CONSTRAINT fk_identity_user_role_assigned_by
        FOREIGN KEY (assigned_by) REFERENCES identity.app_user (id) ON DELETE SET NULL
);

CREATE INDEX ix_identity_user_role_role
    ON identity.user_role (role_id, user_id);
CREATE INDEX ix_identity_user_role_assigned_by
    ON identity.user_role (assigned_by) WHERE assigned_by IS NOT NULL;

CREATE TABLE identity.role_permission (
    role_id UUID NOT NULL,
    permission_id UUID NOT NULL,
    CONSTRAINT pk_identity_role_permission PRIMARY KEY (role_id, permission_id),
    CONSTRAINT fk_identity_role_permission_role
        FOREIGN KEY (role_id) REFERENCES identity.role (id) ON DELETE RESTRICT,
    CONSTRAINT fk_identity_role_permission_permission
        FOREIGN KEY (permission_id) REFERENCES identity.permission (id) ON DELETE RESTRICT
);

CREATE INDEX ix_identity_role_permission_permission
    ON identity.role_permission (permission_id, role_id);
