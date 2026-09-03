package com.spacefit.customer;

import com.spacefit.customer.domain.DomainValidationException;
import com.spacefit.customer.event.CustomerCreatedEvent;
import com.spacefit.identity.application.RegisterCustomerAccount;
import com.spacefit.identity.application.model.PasswordInput;
import com.spacefit.identity.application.model.RegisterCustomerCommand;
import com.spacefit.identity.application.port.PasswordHashingPort;
import com.spacefit.identity.application.port.SessionPort;
import com.spacefit.identity.domain.user.PasswordHash;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = "spring.docker.compose.enabled=false")
@RecordApplicationEvents
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class CustomerIdentityTransactionalIntegrationTest {

	@Container
	@ServiceConnection
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
			.withDatabaseName("spacefit_customer_identity_test")
			.withUsername("spacefit")
			.withPassword("spacefit_test");

	@MockitoBean PasswordHashingPort passwordHashing;
	@MockitoBean SessionPort sessions;

	@Autowired RegisterCustomerAccount registration;
	@Autowired JdbcTemplate jdbc;
	@Autowired ApplicationEvents applicationEvents;

	@BeforeEach
	void hashPasswords() {
		when(passwordHashing.encode(any(char[].class))).thenReturn(new PasswordHash("{bcrypt}encoded"));
	}

	@Test
	void commitsIdentityAndCustomerTogetherThroughTheirPublicBoundary() {
		registration.register(command("integrated@example.com", "11999999999"));

		UUID userId = jdbc.queryForObject(
				"select id from identity.app_user where email = 'integrated@example.com'", UUID.class);
		assertEquals(1, count("select count(*) from customer.customer where user_id = ?", userId));
		assertEquals(1, applicationEvents.stream(CustomerCreatedEvent.class).count());
	}

	@Test
	void rollsBackIdentityWhenRealCustomerValidationFails() {
		int usersBefore = count("select count(*) from identity.app_user");
		int customersBefore = count("select count(*) from customer.customer");

		assertThrows(DomainValidationException.class,
				() -> registration.register(command("joint-rollback@example.com", "--------")));

		assertEquals(usersBefore, count("select count(*) from identity.app_user"));
		assertEquals(customersBefore, count("select count(*) from customer.customer"));
		assertEquals(0, count("select count(*) from identity.app_user where email = ?",
				"joint-rollback@example.com"));
		assertEquals(0, count("select count(*) from customer.customer c join identity.app_user u on u.id = c.user_id "
				+ "where u.email = ?", "joint-rollback@example.com"));
		assertEquals(0, applicationEvents.stream(CustomerCreatedEvent.class).count());
	}

	private RegisterCustomerCommand command(String email, String phone) {
		return new RegisterCustomerCommand(email,
				new PasswordInput("correct horse battery staple".toCharArray()),
				"Maria da Silva", phone, UUID.randomUUID());
	}

	private int count(String sql, Object... arguments) {
		return jdbc.queryForObject(sql, Integer.class, arguments);
	}
}
