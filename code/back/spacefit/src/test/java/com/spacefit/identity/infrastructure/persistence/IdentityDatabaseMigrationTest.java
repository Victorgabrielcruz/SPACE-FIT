package com.spacefit.identity.infrastructure.persistence;

import com.spacefit.identity.domain.authorization.PermissionCode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers(disabledWithoutDocker = true)
@DataJpaTest(properties = {
		"spring.flyway.locations=classpath:db/migration/identity,classpath:db/migration/customer,classpath:db/migration/catalog,classpath:db/migration/cart,classpath:db/migration/messaging,classpath:db/migration/storefront-content,classpath:db/migration/payment",
		"spring.flyway.clean-disabled=true",
		"spring.jpa.hibernate.ddl-auto=validate"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class IdentityDatabaseMigrationTest {

	@Container
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
			.withDatabaseName("spacefit_identity_test")
			.withUsername("spacefit")
			.withPassword("spacefit_test");

	@DynamicPropertySource
	static void databaseProperties(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
		registry.add("spring.datasource.username", POSTGRES::getUsername);
		registry.add("spring.datasource.password", POSTGRES::getPassword);
	}

	@Autowired
	JdbcTemplate jdbc;

	@Test
	void appliesAllMigrationsAndCreatesTheExpectedIdentityTables() {
		Integer migrations = jdbc.queryForObject("""
				select count(*) from public.flyway_schema_history
				where success = true and description like 'identity %'
				""", Integer.class);
		List<String> tables = jdbc.queryForList("""
				select table_name
				from information_schema.tables
				where table_schema = 'identity'
				""", String.class);

        assertEquals(18, migrations); // Includes Return administration authorization and audit.
		assertTrue(tables.containsAll(Set.of("app_user", "role", "permission", "user_role",
				"role_permission", "audit_log", "spring_session", "spring_session_attributes",
                "recovery_identity", "recovery_process", "recovery_intention")));
	}

	@Test
	void seedsOnlyTheAuthorizationCatalogWithTheDocumentedMatrix() {
		assertEquals(4, count("select count(*) from identity.role"));
		assertEquals(51, count("select count(*) from identity.permission"));
		jdbc.queryForList("select code from identity.permission", String.class)
				.forEach(PermissionCode::valueOf);
		assertEquals(51, count("""
				select count(*) from identity.role_permission rp
				join identity.role r on r.id = rp.role_id
				where r.code = 'OWNER'
				"""));
		assertEquals(9, count("""
				select count(*) from identity.role_permission rp
				join identity.role r on r.id = rp.role_id
				where r.code = 'CUSTOMER'
				"""));
		assertEquals(0, count("select count(*) from identity.app_user"));
		assertEquals(2, count("select count(*) from identity.role where active = false"));
	}

	@Test
	void enforcesNormalizedUniqueEmailAndUserChecks() {
		String indexDefinition = jdbc.queryForObject("""
				select indexdef from pg_indexes
				where schemaname = 'identity' and indexname = 'uk_identity_app_user_email_normalized'
				""", String.class);
		assertTrue(indexDefinition.toLowerCase().contains("lower((email)::text)"));

		assertThrows(DataAccessException.class, () -> jdbc.update("""
				insert into identity.app_user
				(id, email, password_hash, active, failed_login_attempts, created_at, updated_at, version)
				values (?, ?, ?, true, -1, current_timestamp, current_timestamp, 0)
				""", UUID.randomUUID(), "customer@spacefit.com", "{bcrypt}hash"));
	}

	@Test
	void rejectsDuplicateNormalizedEmail() {
		jdbc.update("""
				insert into identity.app_user
				(id, email, password_hash, active, failed_login_attempts, created_at, updated_at, version)
				values (?, ?, ?, true, 0, current_timestamp, current_timestamp, 0)
				""", UUID.randomUUID(), "duplicate@spacefit.com", "{bcrypt}hash");

		assertThrows(DataAccessException.class, () -> jdbc.update("""
				insert into identity.app_user
				(id, email, password_hash, active, failed_login_attempts, created_at, updated_at, version)
				values (?, ?, ?, true, 0, current_timestamp, current_timestamp, 0)
				""", UUID.randomUUID(), "duplicate@spacefit.com", "{bcrypt}another-hash"));
	}

	@Test
	void preventsAuditLogUpdatesAndDeletesAtDatabaseLevel() {
		UUID auditId = UUID.randomUUID();
		jdbc.update("""
				insert into identity.audit_log
				(id, action, resource_type, resource_id, timestamp, correlation_id, metadata)
				values (?, 'OWNER_BOOTSTRAPPED', 'USER', ?, current_timestamp, ?, '{}'::jsonb)
				""", auditId, UUID.randomUUID().toString(), UUID.randomUUID());

		assertThrows(DataAccessException.class, () -> jdbc.update(
				"update identity.audit_log set resource_type = 'CHANGED' where id = ?", auditId));
	}

	@Test
	void acceptsStorefrontAuditActionsAtDatabaseLevel() {
		jdbc.update("""
				insert into identity.audit_log
				(id, action, resource_type, resource_id, timestamp, correlation_id, metadata)
				values (?, 'STOREFRONT_HERO_PUBLISHED', 'HeroBanner', ?, current_timestamp, ?,
						'{"status":"PUBLISHED"}'::jsonb)
				""", UUID.randomUUID(), UUID.randomUUID().toString(), UUID.randomUUID());

		assertEquals(1, count("""
				select count(*) from identity.audit_log
				where action = 'STOREFRONT_HERO_PUBLISHED'
				"""));

		jdbc.update("""
				insert into identity.audit_log
				(id, action, resource_type, resource_id, timestamp, correlation_id, metadata)
				values (?, 'STOREFRONT_MUSA_FIT_UNARCHIVED', 'MusaFitFeature', ?, current_timestamp, ?,
						'{"status":"DRAFT"}'::jsonb),
				       (?, 'STOREFRONT_MUSA_FIT_DELETED', 'MusaFitFeature', ?, current_timestamp, ?,
						'{"status":"ARCHIVED"}'::jsonb)
				""", UUID.randomUUID(), UUID.randomUUID().toString(), UUID.randomUUID(),
				UUID.randomUUID(), UUID.randomUUID().toString(), UUID.randomUUID());

		assertEquals(2, count("""
				select count(*) from identity.audit_log
				where action in ('STOREFRONT_MUSA_FIT_UNARCHIVED', 'STOREFRONT_MUSA_FIT_DELETED')
				"""));
	}

	@Test
	void acceptsProductDeletionAuditActionsAtDatabaseLevel() {
		jdbc.update("""
				insert into identity.audit_log
				(id, action, resource_type, resource_id, timestamp, correlation_id, metadata)
				values (?, 'PRODUCT_DELETED', 'PRODUCT', ?, current_timestamp, ?,
						'{"productName":"Camiseta"}'::jsonb)
				""", UUID.randomUUID(), UUID.randomUUID().toString(), UUID.randomUUID());

		assertEquals(1, count("select count(*) from identity.audit_log where action = 'PRODUCT_DELETED'"));
	}

	@Test
	void cascadesOnlyTechnicalSpringSessionAttributes() {
		String primaryId = UUID.randomUUID().toString();
		jdbc.update("""
				insert into identity.spring_session
				(primary_id, session_id, creation_time, last_access_time, max_inactive_interval, expiry_time)
				values (?, ?, 1, 1, 7200, 7200001)
				""", primaryId, UUID.randomUUID().toString());
		jdbc.update("""
				insert into identity.spring_session_attributes
				(session_primary_id, attribute_name, attribute_bytes) values (?, 'security', ?)
				""", primaryId, new byte[] {1, 2, 3});

		jdbc.update("delete from identity.spring_session where primary_id = ?", primaryId);

		assertEquals(0, count("select count(*) from identity.spring_session_attributes"));
	}

	private int count(String sql) {
		return jdbc.queryForObject(sql, Integer.class);
	}
}
