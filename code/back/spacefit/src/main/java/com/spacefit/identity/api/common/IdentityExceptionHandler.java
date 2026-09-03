package com.spacefit.identity.api.common;

import com.spacefit.identity.application.ApplicationAccessDeniedException;
import com.spacefit.identity.application.EmailAlreadyRegisteredException;
import com.spacefit.identity.application.CustomerRegistrationNotFoundException;
import com.spacefit.identity.application.InvalidCredentialsException;
import com.spacefit.identity.application.InvalidRoleSelectionException;
import com.spacefit.identity.application.RoleNotFoundException;
import com.spacefit.identity.application.UnauthenticatedException;
import com.spacefit.identity.application.UserNotFoundException;
import com.spacefit.identity.domain.DomainValidationException;
import com.spacefit.identity.domain.authorization.InactiveRoleException;
import com.spacefit.identity.domain.user.LastOwnerException;
import com.spacefit.identity.domain.user.UserInactiveException;
import com.spacefit.identity.domain.user.UserLockedException;
import com.spacefit.shared.CorrelationContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

@RestControllerAdvice(basePackages = "com.spacefit.identity.api")
public final class IdentityExceptionHandler {

	private static final Logger LOGGER = LoggerFactory.getLogger(IdentityExceptionHandler.class);
	private static final String GENERIC_BAD_REQUEST = "Request is invalid";

	private final Clock clock;

	public IdentityExceptionHandler(Clock clock) {
		this.clock = clock;
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	ResponseEntity<ApiErrorResponse> validation(MethodArgumentNotValidException exception,
			HttpServletRequest request) {
		List<FieldErrorResponse> fields = exception.getBindingResult().getFieldErrors().stream()
				.map(error -> new FieldErrorResponse(error.getField(), error.getDefaultMessage()))
				.toList();
		return response(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", GENERIC_BAD_REQUEST, fields, request);
	}

	@ExceptionHandler({HttpMessageNotReadableException.class, ConstraintViolationException.class,
			HandlerMethodValidationException.class, MethodArgumentTypeMismatchException.class,
			MissingRequestHeaderException.class})
	ResponseEntity<ApiErrorResponse> malformedRequest(Exception exception, HttpServletRequest request) {
		return response(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", GENERIC_BAD_REQUEST, List.of(), request);
	}

	@ExceptionHandler(DomainValidationException.class)
	ResponseEntity<ApiErrorResponse> domainValidation(DomainValidationException exception,
			HttpServletRequest request) {
		return response(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", exception.getMessage(), List.of(), request);
	}

	@ExceptionHandler(EmailAlreadyRegisteredException.class)
	ResponseEntity<ApiErrorResponse> duplicatedEmail(EmailAlreadyRegisteredException exception,
			HttpServletRequest request) {
		return response(HttpStatus.CONFLICT, "EMAIL_ALREADY_REGISTERED", exception.getMessage(), List.of(), request);
	}

	@ExceptionHandler({InvalidCredentialsException.class, UserLockedException.class,
			UserInactiveException.class})
	ResponseEntity<ApiErrorResponse> invalidCredentials(RuntimeException exception, HttpServletRequest request) {
		return response(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid email or password",
				List.of(), request);
	}

	@ExceptionHandler(UnauthenticatedException.class)
	ResponseEntity<ApiErrorResponse> unauthenticated(UnauthenticatedException exception, HttpServletRequest request) {
		return response(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", exception.getMessage(), List.of(), request);
	}

	@ExceptionHandler(ApplicationAccessDeniedException.class)
	ResponseEntity<ApiErrorResponse> accessDenied(ApplicationAccessDeniedException exception,
			HttpServletRequest request) {
		return response(HttpStatus.FORBIDDEN, "ACCESS_DENIED",
				"You do not have permission to perform this operation", List.of(), request);
	}

	@ExceptionHandler(UserNotFoundException.class)
	ResponseEntity<ApiErrorResponse> userNotFound(UserNotFoundException exception, HttpServletRequest request) {
		return response(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", exception.getMessage(), List.of(), request);
	}

	@ExceptionHandler(CustomerRegistrationNotFoundException.class)
	ResponseEntity<ApiErrorResponse> registrationNotFound(CustomerRegistrationNotFoundException exception,
			HttpServletRequest request) {
		return response(HttpStatus.NOT_FOUND, "REGISTRATION_NOT_FOUND", exception.getMessage(), List.of(), request);
	}

	@ExceptionHandler(RoleNotFoundException.class)
	ResponseEntity<ApiErrorResponse> roleNotFound(RoleNotFoundException exception, HttpServletRequest request) {
		return response(HttpStatus.NOT_FOUND, "ROLE_NOT_FOUND", exception.getMessage(), List.of(), request);
	}

	@ExceptionHandler({LastOwnerException.class, InactiveRoleException.class,
			InvalidRoleSelectionException.class, OptimisticLockingFailureException.class})
	ResponseEntity<ApiErrorResponse> conflict(RuntimeException exception, HttpServletRequest request) {
		String code = exception instanceof LastOwnerException ? "LAST_OWNER_REQUIRED" : "IDENTITY_CONFLICT";
		return response(HttpStatus.CONFLICT, code, exception.getMessage(), List.of(), request);
	}

	@ExceptionHandler(Exception.class)
	ResponseEntity<ApiErrorResponse> unexpected(Exception exception, HttpServletRequest request) {
		UUID correlationId = correlationId(request);
		LOGGER.error("Unhandled Identity API failure, correlationId={}", correlationId, exception);
		return response(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "An unexpected error occurred",
				List.of(), request, correlationId);
	}

	private ResponseEntity<ApiErrorResponse> response(HttpStatus status, String error, String message,
			List<FieldErrorResponse> fieldErrors, HttpServletRequest request) {
		return response(status, error, message, fieldErrors, request, correlationId(request));
	}

	private ResponseEntity<ApiErrorResponse> response(HttpStatus status, String error, String message,
			List<FieldErrorResponse> fieldErrors, HttpServletRequest request, UUID correlationId) {
		ApiErrorResponse body = new ApiErrorResponse(clock.instant(), status.value(), error, message,
				request.getRequestURI(), correlationId, fieldErrors);
		return ResponseEntity.status(status)
				.header(CorrelationIdResolver.HEADER_NAME, correlationId.toString())
				.body(body);
	}

	private UUID correlationId(HttpServletRequest request) {
		Object resolved = request.getAttribute(CorrelationContext.REQUEST_ATTRIBUTE);
		if (resolved instanceof UUID correlationId) {
			return correlationId;
		}
		String value = request.getHeader(CorrelationIdResolver.HEADER_NAME);
		if (value != null) {
			try {
				return UUID.fromString(value.trim());
			} catch (IllegalArgumentException ignored) {
				// Invalid external identifiers are never reflected in error payloads.
			}
		}
		return UUID.randomUUID();
	}
}
