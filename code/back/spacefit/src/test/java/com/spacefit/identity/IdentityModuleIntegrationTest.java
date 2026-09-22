package com.spacefit.identity;

import com.spacefit.messaging.BusinessMessagePublisher;
import com.spacefit.shared.AuditApi;
import com.spacefit.shared.CorrelationContext;
import com.spacefit.shared.CurrentActor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@Testcontainers(disabledWithoutDocker = true)
@ApplicationModuleTest
class IdentityModuleIntegrationTest {

	@Container
	@ServiceConnection
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
			.withDatabaseName("spacefit_identity_module_test")
			.withUsername("spacefit")
			.withPassword("spacefit_test");

	@DynamicPropertySource
	static void databaseProperties(DynamicPropertyRegistry registry) {
		registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
		registry.add("spring.flyway.locations",
				() -> "classpath:db/migration/identity,classpath:db/migration/order");
	}

	@MockitoBean BusinessMessagePublisher messages;

	@Autowired IdentityQueryApi identityQueryApi;
	@Autowired AuditApi auditApi;
	@Autowired CurrentActor currentActor;
	@Autowired CorrelationContext correlationContext;

	@Test
	void bootstrapsIdentityInIsolationWithOnlyItsPublicDependenciesMocked() {
		assertNotNull(identityQueryApi);
		assertNotNull(auditApi);
		assertNotNull(currentActor);
		assertNotNull(correlationContext);
	}
}
