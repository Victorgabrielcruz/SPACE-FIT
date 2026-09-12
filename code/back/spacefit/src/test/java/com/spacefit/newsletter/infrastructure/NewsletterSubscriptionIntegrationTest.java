package com.spacefit.newsletter.infrastructure;

import com.spacefit.newsletter.application.NewsletterSubscriptionService;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Testcontainers(disabledWithoutDocker = true)
class NewsletterSubscriptionIntegrationTest {
    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine");

    @Test
    void migratesAndPersistsOneConsentForRepeatedNormalizedEmails() {
        var source = new DriverManagerDataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
        Flyway.configure().dataSource(source).locations("classpath:db/migration/newsletter").load().migrate();
        var jdbc = new JdbcTemplate(source);
        var now = Instant.parse("2026-09-11T15:00:00Z");
        var service = new NewsletterSubscriptionService(new JdbcNewsletterSubscriptions(jdbc),
                Clock.fixed(now, ZoneOffset.UTC));
        service.subscribe(" Musa@Example.com ");
        service.subscribe("musa@example.com");
        assertEquals(1, jdbc.queryForObject("SELECT count(*) FROM newsletter.subscription", Integer.class));
        assertEquals("musa@example.com", jdbc.queryForObject("SELECT email FROM newsletter.subscription", String.class));
        assertEquals(now, jdbc.queryForObject("SELECT consented_at FROM newsletter.subscription", java.sql.Timestamp.class).toInstant());
        assertEquals("home-v1", jdbc.queryForObject("SELECT consent_version FROM newsletter.subscription", String.class));
    }
}
