package com.spacefit.customer.api.common;

import com.spacefit.customer.application.CustomerAccessDeniedException;
import com.spacefit.customer.application.CustomerAlreadyExistsException;
import com.spacefit.customer.application.CustomerNotFoundException;
import com.spacefit.customer.application.UnauthenticatedCustomerException;
import com.spacefit.customer.domain.DomainValidationException;
import com.spacefit.customer.domain.address.AddressNotFoundException;
import com.spacefit.customer.domain.address.AddressOwnershipException;
import com.spacefit.customer.domain.customer.InactiveCustomerException;
import com.spacefit.shared.CorrelationContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

@RestControllerAdvice(basePackages = "com.spacefit.customer.api")
public final class CustomerExceptionHandler {

	private static final Logger LOGGER = LoggerFactory.getLogger(CustomerExceptionHandler.class);
	private static final String INVALID_REQUEST_MESSAGE = "Request is invalid";

	private final Clock clock;

	public CustomerExceptionHandler(Clock clock) {
		this.clock = clock;
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	ResponseEntity<ApiErrorResponse> validation(MethodArgumentNotValidException exception,
			HttpServletRequest request) {
		List<FieldErrorResponse> fields = exception.getBindingResult().getFieldErrors().stream()
				.map(error -> new FieldErrorResponse(error.getField(), error.getDefaultMessage())).toList();
		return response(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", INVALID_REQUEST_MESSAGE, fields, request);
	}

	@ExceptionHandler({HttpMessageNotReadableException.class, ConstraintViolationException.class,
			HandlerMethodValidationException.class, MethodArgumentTypeMismatchException.class})
	ResponseEntity<ApiErrorResponse> malformed(Exception exception, HttpServletRequest request) {
		return response(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", INVALID_REQUEST_MESSAGE, List.of(), request);
	}

	@ExceptionHandler(DomainValidationException.class)
	ResponseEntity<ApiErrorResponse> domainValidation(DomainValidationException exception,
			HttpServletRequest request) {
		return response(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", exception.getMessage(), List.of(), request);
	}

	@ExceptionHandler(UnauthenticatedCustomerException.class)
	ResponseEntity<ApiErrorResponse> unauthenticated(UnauthenticatedCustomerException exception,
			HttpServletRequest request) {
		return response(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", exception.getMessage(), List.of(), request);
	}

	@ExceptionHandler(CustomerAccessDeniedException.class)
	ResponseEntity<ApiErrorResponse> forbidden(CustomerAccessDeniedException exception,
			HttpServletRequest request) {
		return response(HttpStatus.FORBIDDEN, "ACCESS_DENIED",
				"You do not have permission to perform this operation", List.of(), request);
	}

	@ExceptionHandler(CustomerNotFoundException.class)
	ResponseEntity<ApiErrorResponse> customerNotFound(CustomerNotFoundException exception,
			HttpServletRequest request) {
		return response(HttpStatus.NOT_FOUND, "CUSTOMER_NOT_FOUND", exception.getMessage(), List.of(), request);
	}

	@ExceptionHandler(AddressNotFoundException.class)
	ResponseEntity<ApiErrorResponse> addressNotFound(AddressNotFoundException exception,
			HttpServletRequest request) {
		return response(HttpStatus.NOT_FOUND, "ADDRESS_NOT_FOUND", exception.getMessage(), List.of(), request);
	}

	@ExceptionHandler(AddressOwnershipException.class)
	ResponseEntity<ApiErrorResponse> foreignAddress(AddressOwnershipException exception,
			HttpServletRequest request) {
		return response(HttpStatus.NOT_FOUND, "ADDRESS_NOT_FOUND", "Address not found", List.of(), request);
	}

	@ExceptionHandler(CustomerAlreadyExistsException.class)
	ResponseEntity<ApiErrorResponse> customerConflict(CustomerAlreadyExistsException exception,
			HttpServletRequest request) {
		return response(HttpStatus.CONFLICT, "CUSTOMER_ALREADY_EXISTS", exception.getMessage(), List.of(), request);
	}

	@ExceptionHandler(InactiveCustomerException.class)
	ResponseEntity<ApiErrorResponse> inactiveCustomer(InactiveCustomerException exception,
			HttpServletRequest request) {
		return response(HttpStatus.CONFLICT, "CUSTOMER_INACTIVE", exception.getMessage(), List.of(), request);
	}

	@ExceptionHandler({OptimisticLockingFailureException.class, DataIntegrityViolationException.class})
	ResponseEntity<ApiErrorResponse> persistenceConflict(RuntimeException exception,
			HttpServletRequest request) {
		return response(HttpStatus.CONFLICT, "CUSTOMER_CONFLICT",
				"Customer data was concurrently modified", List.of(), request);
	}

	@ExceptionHandler(Exception.class)
	ResponseEntity<ApiErrorResponse> unexpected(Exception exception, HttpServletRequest request) {
		UUID correlationId = correlationId(request);
		LOGGER.error("Unhandled Customer API failure, correlationId={}", correlationId, exception);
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
				.header(CustomerCorrelationId.HEADER_NAME, correlationId.toString())
				.body(body);
	}

	private UUID correlationId(HttpServletRequest request) {
		Object resolved = request.getAttribute(CorrelationContext.REQUEST_ATTRIBUTE);
		if (resolved instanceof UUID correlationId) {
			return correlationId;
		}
		String value = request.getHeader(CustomerCorrelationId.HEADER_NAME);
		if (value != null) {
			try {
				return UUID.fromString(value.trim());
			} catch (IllegalArgumentException ignored) {
				// Invalid external identifiers are never reflected back.
			}
		}
		return UUID.randomUUID();
	}
}
