package com.spacefit.newsletter.infrastructure;

import com.spacefit.newsletter.application.NewsletterSubscriptions;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;

@Repository
public class JdbcNewsletterSubscriptions implements NewsletterSubscriptions {
    private final JdbcTemplate jdbc;

    public JdbcNewsletterSubscriptions(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void subscribe(String email, Instant consentedAt) {
        jdbc.update("""
                INSERT INTO newsletter.subscription (id, email, consented_at, consent_version, source)
                VALUES (?, ?, ?, 'home-v1', 'STOREFRONT_HOME')
                ON CONFLICT (email) DO NOTHING
                """, UUID.randomUUID(), email, Timestamp.from(consentedAt));
    }
}
