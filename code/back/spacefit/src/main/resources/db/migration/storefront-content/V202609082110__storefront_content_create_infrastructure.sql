CREATE SCHEMA IF NOT EXISTS storefront_content;

CREATE TABLE storefront_content.home_page_configuration (
    id UUID PRIMARY KEY,
    logical_key VARCHAR(16) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    updated_by UUID NOT NULL,
    CONSTRAINT uk_storefront_home_logical_key UNIQUE (logical_key),
    CONSTRAINT ck_storefront_home_logical_key CHECK (logical_key = 'CURRENT'),
    CONSTRAINT ck_storefront_home_version CHECK (version >= 0),
    CONSTRAINT ck_storefront_home_timestamps CHECK (updated_at >= created_at)
);

CREATE TABLE storefront_content.home_section (
    id UUID PRIMARY KEY,
    home_page_id UUID NOT NULL,
    type VARCHAR(32) NOT NULL,
    title VARCHAR(120),
    enabled BOOLEAN NOT NULL,
    position INTEGER NOT NULL,
    CONSTRAINT fk_storefront_section_home FOREIGN KEY (home_page_id)
        REFERENCES storefront_content.home_page_configuration(id) ON DELETE CASCADE,
    CONSTRAINT uk_storefront_section_type UNIQUE (home_page_id, type),
    CONSTRAINT uk_storefront_section_position UNIQUE (home_page_id, position),
    CONSTRAINT ck_storefront_section_type CHECK (type IN ('HERO', 'FEATURED_CATEGORIES', 'NEW_ARRIVALS', 'MUSA_FIT')),
    CONSTRAINT ck_storefront_section_position CHECK (position >= 0),
    CONSTRAINT ck_storefront_section_title CHECK (title IS NULL OR length(btrim(title)) > 0)
);

CREATE TABLE storefront_content.storefront_media (
    id UUID PRIMARY KEY,
    storage_id VARCHAR(255) NOT NULL,
    original_file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(32) NOT NULL,
    size_bytes BIGINT NOT NULL,
    width INTEGER NOT NULL,
    height INTEGER NOT NULL,
    sha256 VARCHAR(64),
    created_at TIMESTAMPTZ NOT NULL,
    created_by UUID NOT NULL,
    CONSTRAINT uk_storefront_media_storage_id UNIQUE (storage_id),
    CONSTRAINT ck_storefront_media_storage_id CHECK (storage_id ~ '^[A-Za-z0-9][A-Za-z0-9._-]*$'),
    CONSTRAINT ck_storefront_media_content_type CHECK (content_type IN ('image/jpeg', 'image/png')),
    CONSTRAINT ck_storefront_media_size CHECK (size_bytes > 0),
    CONSTRAINT ck_storefront_media_dimensions CHECK (width > 0 AND height > 0),
    CONSTRAINT ck_storefront_media_sha256 CHECK (sha256 IS NULL OR sha256 ~ '^[a-f0-9]{64}$')
);
CREATE INDEX ix_storefront_media_sha256 ON storefront_content.storefront_media (sha256);

CREATE TABLE storefront_content.hero_banner (
    id UUID PRIMARY KEY,
    internal_name VARCHAR(120) NOT NULL,
    eyebrow VARCHAR(60),
    title VARCHAR(160) NOT NULL,
    description VARCHAR(500),
    desktop_media_id UUID NOT NULL,
    mobile_media_id UUID,
    image_alt VARCHAR(180),
    decorative_image BOOLEAN NOT NULL,
    focal_x INTEGER NOT NULL,
    focal_y INTEGER NOT NULL,
    link_type VARCHAR(32) NOT NULL,
    link_target_id UUID,
    internal_path VARCHAR(512),
    cta_label VARCHAR(40),
    status VARCHAR(16) NOT NULL,
    published_from TIMESTAMPTZ,
    published_until TIMESTAMPTZ,
    priority INTEGER NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by UUID NOT NULL,
    updated_by UUID NOT NULL,
    CONSTRAINT fk_storefront_hero_desktop_media FOREIGN KEY (desktop_media_id)
        REFERENCES storefront_content.storefront_media(id),
    CONSTRAINT fk_storefront_hero_mobile_media FOREIGN KEY (mobile_media_id)
        REFERENCES storefront_content.storefront_media(id),
    CONSTRAINT ck_storefront_hero_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED')),
    CONSTRAINT ck_storefront_hero_priority CHECK (priority >= 0),
    CONSTRAINT ck_storefront_hero_version CHECK (version >= 0),
    CONSTRAINT ck_storefront_hero_focal_point CHECK (focal_x BETWEEN 0 AND 100 AND focal_y BETWEEN 0 AND 100),
    CONSTRAINT ck_storefront_hero_accessibility CHECK ((decorative_image AND image_alt IS NULL)
        OR (NOT decorative_image AND image_alt IS NOT NULL AND length(btrim(image_alt)) > 0)),
    CONSTRAINT ck_storefront_hero_window CHECK (published_from IS NULL OR published_until IS NULL OR published_until > published_from),
    CONSTRAINT ck_storefront_hero_link CHECK (
        (link_type = 'NONE' AND link_target_id IS NULL AND internal_path IS NULL AND cta_label IS NULL)
        OR (link_type IN ('PRODUCT', 'CATEGORY') AND link_target_id IS NOT NULL AND internal_path IS NULL AND cta_label IS NOT NULL)
        OR (link_type = 'INTERNAL_PATH' AND link_target_id IS NULL AND internal_path LIKE '/%' AND internal_path NOT LIKE '//%' AND cta_label IS NOT NULL)
    ),
    CONSTRAINT ck_storefront_hero_timestamps CHECK (updated_at >= created_at)
);
CREATE INDEX ix_storefront_hero_publication
    ON storefront_content.hero_banner (status, published_from, published_until, priority DESC, updated_at DESC);
CREATE INDEX ix_storefront_hero_admin ON storefront_content.hero_banner (updated_at DESC, id);

CREATE TABLE storefront_content.musa_fit_feature (
    id UUID PRIMARY KEY,
    internal_name VARCHAR(120) NOT NULL,
    name VARCHAR(120) NOT NULL,
    subtitle VARCHAR(160),
    quote VARCHAR(600),
    desktop_media_id UUID NOT NULL,
    mobile_media_id UUID,
    image_alt VARCHAR(180),
    decorative_image BOOLEAN NOT NULL,
    focal_x INTEGER NOT NULL,
    focal_y INTEGER NOT NULL,
    link_type VARCHAR(32) NOT NULL,
    link_target_id UUID,
    internal_path VARCHAR(512),
    cta_label VARCHAR(40),
    position INTEGER NOT NULL,
    status VARCHAR(16) NOT NULL,
    published_from TIMESTAMPTZ,
    published_until TIMESTAMPTZ,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by UUID NOT NULL,
    updated_by UUID NOT NULL,
    CONSTRAINT fk_storefront_musa_desktop_media FOREIGN KEY (desktop_media_id)
        REFERENCES storefront_content.storefront_media(id),
    CONSTRAINT fk_storefront_musa_mobile_media FOREIGN KEY (mobile_media_id)
        REFERENCES storefront_content.storefront_media(id),
    CONSTRAINT ck_storefront_musa_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED')),
    CONSTRAINT ck_storefront_musa_position CHECK (position >= 0),
    CONSTRAINT ck_storefront_musa_version CHECK (version >= 0),
    CONSTRAINT ck_storefront_musa_focal_point CHECK (focal_x BETWEEN 0 AND 100 AND focal_y BETWEEN 0 AND 100),
    CONSTRAINT ck_storefront_musa_accessibility CHECK ((decorative_image AND image_alt IS NULL)
        OR (NOT decorative_image AND image_alt IS NOT NULL AND length(btrim(image_alt)) > 0)),
    CONSTRAINT ck_storefront_musa_window CHECK (published_from IS NULL OR published_until IS NULL OR published_until > published_from),
    CONSTRAINT ck_storefront_musa_link CHECK (
        (link_type = 'NONE' AND link_target_id IS NULL AND internal_path IS NULL AND cta_label IS NULL)
        OR (link_type IN ('PRODUCT', 'CATEGORY') AND link_target_id IS NOT NULL AND internal_path IS NULL AND cta_label IS NOT NULL)
        OR (link_type = 'INTERNAL_PATH' AND link_target_id IS NULL AND internal_path LIKE '/%' AND internal_path NOT LIKE '//%' AND cta_label IS NOT NULL)
    ),
    CONSTRAINT ck_storefront_musa_timestamps CHECK (updated_at >= created_at)
);
CREATE UNIQUE INDEX uk_storefront_musa_active_position
    ON storefront_content.musa_fit_feature (position) WHERE status <> 'ARCHIVED';
CREATE INDEX ix_storefront_musa_publication
    ON storefront_content.musa_fit_feature (status, published_from, published_until, position, id);
CREATE INDEX ix_storefront_musa_admin ON storefront_content.musa_fit_feature (position, id);

CREATE TABLE storefront_content.featured_category_slot (
    id UUID PRIMARY KEY,
    home_page_id UUID NOT NULL,
    category_id UUID NOT NULL,
    position INTEGER NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_storefront_featured_home FOREIGN KEY (home_page_id)
        REFERENCES storefront_content.home_page_configuration(id) ON DELETE CASCADE,
    CONSTRAINT uk_storefront_featured_category UNIQUE (home_page_id, category_id),
    CONSTRAINT uk_storefront_featured_position UNIQUE (home_page_id, position),
    CONSTRAINT ck_storefront_featured_position CHECK (position >= 0),
    CONSTRAINT ck_storefront_featured_timestamps CHECK (updated_at >= created_at)
);

INSERT INTO storefront_content.home_page_configuration
    (id, logical_key, version, created_at, updated_at, updated_by)
VALUES
    ('5f000000-0000-0000-0000-000000000001', 'CURRENT', 0, current_timestamp, current_timestamp,
     '5f000000-0000-0000-0000-000000000000');

INSERT INTO storefront_content.home_section (id, home_page_id, type, title, enabled, position) VALUES
    ('5f000000-0000-0000-0000-000000000011', '5f000000-0000-0000-0000-000000000001', 'HERO', NULL, true, 0),
    ('5f000000-0000-0000-0000-000000000012', '5f000000-0000-0000-0000-000000000001', 'FEATURED_CATEGORIES', 'Categorias em destaque', true, 1),
    ('5f000000-0000-0000-0000-000000000013', '5f000000-0000-0000-0000-000000000001', 'NEW_ARRIVALS', NULL, true, 2),
    ('5f000000-0000-0000-0000-000000000014', '5f000000-0000-0000-0000-000000000001', 'MUSA_FIT', 'Musa Fit', true, 3);
