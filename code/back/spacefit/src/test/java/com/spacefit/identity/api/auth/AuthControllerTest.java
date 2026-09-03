package com.spacefit.identity.api.auth;

import com.spacefit.identity.api.common.CorrelationIdResolver;
import com.spacefit.identity.api.common.IdentityExceptionHandler;
import com.spacefit.identity.application.AuthenticationService;
import com.spacefit.identity.application.InvalidCredentialsException;
import com.spacefit.identity.application.RegisterCustomerAccount;
import com.spacefit.identity.application.model.AuthSessionView;
import com.spacefit.identity.application.model.CustomerRegistrationView;
import com.spacefit.identity.application.model.RegisterCustomerCommand;
import com.spacefit.identity.domain.authorization.PermissionCode;
import com.spacefit.identity.domain.authorization.RoleCode;
import com.spacefit.identity.domain.user.CustomerRegistrationStatus;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.web.csrf.DefaultCsrfToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthControllerTest {

	private static final Instant NOW = Instant.parse("2026-09-02T12:00:00Z");
	private static final UUID CORRELATION_ID = UUID.fromString("07a0bfbe-14e4-44a6-aaff-c92ab96d3481");

	@Test
	void acceptsCustomerRegistrationAndReturnsPendingProjection() throws Exception {
		RegisterCustomerAccount registration = mock(RegisterCustomerAccount.class);
		AuthenticationService authentication = mock(AuthenticationService.class);
		UUID userId = UUID.randomUUID();
		when(registration.register(any())).thenReturn(new CustomerRegistrationView(
				userId, userId, null, CustomerRegistrationStatus.PENDING));
		MockMvc mvc = mvc(new AuthController(registration, authentication,
				new CorrelationIdResolver(() -> CORRELATION_ID)));

		mvc.perform(post("/api/v1/auth/register")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"email":"customer@spacefit.com","password":"correct horse battery staple",
						 "fullName":"Space Fit Customer","phone":"(31) 99999-0000"}
						"""))
				.andExpect(status().isAccepted())
				.andExpect(header().string(CorrelationIdResolver.HEADER_NAME, CORRELATION_ID.toString()))
				.andExpect(header().string("Location", "/api/v1/auth/registrations/" + userId))
				.andExpect(header().string("Cache-Control", "no-store"))
				.andExpect(jsonPath("$.userId").value(userId.toString()))
				.andExpect(jsonPath("$.requestId").value(userId.toString()))
				.andExpect(jsonPath("$.status").value("PENDING"))
				.andExpect(jsonPath("$.customerId").doesNotExist())
				.andExpect(jsonPath("$.roles").doesNotExist())
				.andExpect(jsonPath("$.passwordHash").doesNotExist())
				.andExpect(jsonPath("$.sessionId").doesNotExist())
				.andExpect(jsonPath("$.failedLoginAttempts").doesNotExist());

		org.mockito.ArgumentCaptor<RegisterCustomerCommand> command =
				org.mockito.ArgumentCaptor.forClass(RegisterCustomerCommand.class);
		verify(registration).register(command.capture());
		assertEquals(CORRELATION_ID, command.getValue().correlationId());
		assertFalse(command.getValue().password().toString().contains("correct horse"));
	}

	@Test
	void rejectsInvalidPayloadWithStructuredFieldErrors() throws Exception {
		MockMvc mvc = mvc(new AuthController(mock(RegisterCustomerAccount.class), mock(AuthenticationService.class),
				new CorrelationIdResolver(() -> CORRELATION_ID)));

		mvc.perform(post("/api/v1/auth/register")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"email":"not-an-email","password":"short","fullName":""}
						"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.fieldErrors").isArray())
				.andExpect(jsonPath("$.fieldErrors.length()").value(4));
	}

	@Test
	void mapsInvalidLoginToGenericUnauthorizedResponse() throws Exception {
		AuthenticationService authentication = mock(AuthenticationService.class);
		when(authentication.login(any())).thenThrow(new InvalidCredentialsException());
		MockMvc mvc = mvc(new AuthController(mock(RegisterCustomerAccount.class), authentication,
				new CorrelationIdResolver(() -> CORRELATION_ID)));

		mvc.perform(post("/api/v1/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"email":"missing@spacefit.com","password":"incorrect password value"}
						"""))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.error").value("INVALID_CREDENTIALS"))
				.andExpect(jsonPath("$.message").value("Invalid email or password"));
	}

	@Test
	void rejectsPublicRegistrationPayloadThatTriesToAssignOwnerRole() throws Exception {
		RegisterCustomerAccount registration = mock(RegisterCustomerAccount.class);
		MockMvc mvc = mvc(new AuthController(registration, mock(AuthenticationService.class),
				new CorrelationIdResolver(() -> CORRELATION_ID)));

		mvc.perform(post("/api/v1/auth/register")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"email":"customer@spacefit.com","password":"correct horse battery staple",
						 "fullName":"Space Fit Customer","role":"OWNER"}
						"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("INVALID_REQUEST"));
		org.mockito.Mockito.verifyNoInteractions(registration);
	}

	@Test
	void returnsCurrentSessionAndDelegatesServerSideLogout() {
		AuthenticationService authentication = mock(AuthenticationService.class);
		UUID userId = UUID.randomUUID();
		when(authentication.getCurrentSession()).thenReturn(new AuthSessionView(userId, null,
				Set.of(RoleCode.OWNER), Set.of(PermissionCode.USER_MANAGE), true));
		AuthController controller = new AuthController(mock(RegisterCustomerAccount.class), authentication,
				new CorrelationIdResolver(() -> CORRELATION_ID));

		var session = controller.session();
		var logout = controller.logout();

		assertEquals(userId, session.getBody().userId());
		assertEquals(204, logout.getStatusCode().value());
		verify(authentication).logout();
	}

	@Test
	void exposesCsrfTokenWithoutCaching() {
		AuthController controller = new AuthController(mock(RegisterCustomerAccount.class),
				mock(AuthenticationService.class), new CorrelationIdResolver(() -> CORRELATION_ID));

		var response = controller.csrf(new DefaultCsrfToken("X-XSRF-TOKEN", "_csrf", "token-value"));

		assertEquals("token-value", response.getBody().token());
		assertEquals("no-store", response.getHeaders().getCacheControl());
	}

	private static MockMvc mvc(AuthController controller) {
		LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
		validator.afterPropertiesSet();
		return MockMvcBuilders.standaloneSetup(controller)
				.setValidator(validator)
				.setControllerAdvice(new IdentityExceptionHandler(Clock.fixed(NOW, ZoneOffset.UTC)))
				.build();
	}
}
