CREATE SCHEMA IF NOT EXISTS newsletter;

CREATE TABLE newsletter.subscription (
    id UUID PRIMARY KEY,
    email VARCHAR(254) NOT NULL,
    consented_at TIMESTAMPTZ NOT NULL,
    consent_version VARCHAR(32) NOT NULL,
    source VARCHAR(32) NOT NULL,
    CONSTRAINT uk_newsletter_subscription_email UNIQUE (email),
    CONSTRAINT ck_newsletter_subscription_email CHECK (email = lower(btrim(email)) AND length(email) > 3)
);
