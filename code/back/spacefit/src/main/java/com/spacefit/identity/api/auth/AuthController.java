package com.spacefit.identity.api.auth;

import com.spacefit.identity.api.common.CorrelationIdResolver;
import com.spacefit.identity.application.AuthenticationService;
import com.spacefit.identity.application.RegisterCustomerAccount;
import com.spacefit.identity.application.model.LoginCommand;
import com.spacefit.identity.application.model.PasswordInput;
import com.spacefit.identity.application.model.RegisterCustomerCommand;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
public final class AuthController {

	private final RegisterCustomerAccount registration;
	private final AuthenticationService authentication;
	private final CorrelationIdResolver correlationIds;

	public AuthController(RegisterCustomerAccount registration, AuthenticationService authentication,
			CorrelationIdResolver correlationIds) {
		this.registration = registration;
		this.authentication = authentication;
		this.correlationIds = correlationIds;
	}

	@GetMapping("/csrf")
	public ResponseEntity<CsrfResponse> csrf(CsrfToken csrfToken) {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(CsrfResponse.from(csrfToken));
	}

	@PostMapping("/register")
	public ResponseEntity<CustomerRegistrationResponse> register(@Valid @RequestBody RegisterCustomerRequest request,
			@RequestHeader(value = CorrelationIdResolver.HEADER_NAME, required = false) String correlationHeader) {
		UUID correlationId = correlationIds.resolve(correlationHeader);
		try (PasswordInput password = password(request.password())) {
			RegisterCustomerCommand command = new RegisterCustomerCommand(request.email(), password,
					request.fullName(), request.phone(), correlationId);
			CustomerRegistrationResponse response = CustomerRegistrationResponse.from(registration.register(command));
			return ResponseEntity.status(HttpStatus.ACCEPTED)
					.location(java.net.URI.create("/api/v1/auth/registrations/" + response.userId()))
					.header(CorrelationIdResolver.HEADER_NAME, correlationId.toString())
					.cacheControl(CacheControl.noStore())
					.body(response);
		}
	}

	@GetMapping("/registrations/{userId}")
	public ResponseEntity<CustomerRegistrationResponse> registrationStatus(@PathVariable UUID userId) {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(CustomerRegistrationResponse.from(registration.status(userId)));
	}

	@PostMapping("/login")
	public ResponseEntity<AuthSessionResponse> login(@Valid @RequestBody LoginRequest request,
			@RequestHeader(value = CorrelationIdResolver.HEADER_NAME, required = false) String correlationHeader) {
		UUID correlationId = correlationIds.resolve(correlationHeader);
		try (PasswordInput password = password(request.password())) {
			AuthSessionResponse response = AuthSessionResponse.from(authentication.login(
					new LoginCommand(request.email(), password, correlationId)));
			return ResponseEntity.ok()
					.header(CorrelationIdResolver.HEADER_NAME, correlationId.toString())
					.cacheControl(CacheControl.noStore())
					.body(response);
		}
	}

	@PostMapping("/logout")
	public ResponseEntity<Void> logout() {
		authentication.logout();
		return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
	}

	@GetMapping("/session")
	public ResponseEntity<AuthSessionResponse> session() {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(AuthSessionResponse.from(authentication.getCurrentSession()));
	}

	private static PasswordInput password(String value) {
		char[] characters = value.toCharArray();
		try {
			return new PasswordInput(characters);
		} finally {
			Arrays.fill(characters, '\0');
		}
	}
}
