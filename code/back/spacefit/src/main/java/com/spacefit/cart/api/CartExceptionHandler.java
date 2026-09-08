package com.spacefit.cart.api;

import com.spacefit.cart.application.ActiveCartNotFoundException;
import com.spacefit.cart.application.CartConcurrentUpdateException;
import com.spacefit.cart.application.CartNotFoundException;
import com.spacefit.cart.application.CartOwnershipException;
import com.spacefit.cart.application.CatalogQuoteMismatchException;
import com.spacefit.cart.application.CatalogQuoteUnavailableException;
import com.spacefit.cart.application.UnauthenticatedCartException;
import com.spacefit.cart.application.VariantUnavailableForCartException;
import com.spacefit.cart.domain.CartConflictException;
import com.spacefit.cart.domain.DomainValidationException;
import com.spacefit.cart.domain.cart.CartItemNotFoundException;
import com.spacefit.catalog.CatalogItemNotFoundException;
import com.spacefit.shared.CorrelationContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

@RestControllerAdvice(basePackages = "com.spacefit.cart.api")
public final class CartExceptionHandler {

	public static final String CORRELATION_HEADER = "X-Correlation-ID";
	private static final Logger LOGGER = LoggerFactory.getLogger(CartExceptionHandler.class);
	private final Clock clock;

	public CartExceptionHandler(Clock clock) {
		this.clock = clock;
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	ResponseEntity<ApiErrorResponse> validation(MethodArgumentNotValidException exception,
			HttpServletRequest request) {
		List<FieldErrorResponse> fields = exception.getBindingResult().getFieldErrors().stream()
				.map(error -> new FieldErrorResponse(error.getField(), error.getDefaultMessage())).toList();
		return response(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Request is invalid", fields, request);
	}

	@ExceptionHandler({HttpMessageNotReadableException.class, ConstraintViolationException.class,
			HandlerMethodValidationException.class, MethodArgumentTypeMismatchException.class})
	ResponseEntity<ApiErrorResponse> malformed(Exception exception, HttpServletRequest request) {
		return response(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "Request is invalid", List.of(), request);
	}

	@ExceptionHandler(DomainValidationException.class)
	ResponseEntity<ApiErrorResponse> invalidDomain(DomainValidationException exception,
			HttpServletRequest request) {
		return response(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", exception.getMessage(), List.of(), request);
	}

	@ExceptionHandler(UnauthenticatedCartException.class)
	ResponseEntity<ApiErrorResponse> unauthenticated(UnauthenticatedCartException exception,
			HttpServletRequest request) {
		return response(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", exception.getMessage(), List.of(), request);
	}

	@ExceptionHandler({CartItemNotFoundException.class, CartNotFoundException.class,
			ActiveCartNotFoundException.class, CartOwnershipException.class,
			CatalogItemNotFoundException.class})
	ResponseEntity<ApiErrorResponse> notFound(RuntimeException exception, HttpServletRequest request) {
		return response(HttpStatus.NOT_FOUND, "CART_RESOURCE_NOT_FOUND", "Cart resource not found",
				List.of(), request);
	}

	@ExceptionHandler(CartConcurrentUpdateException.class)
	ResponseEntity<ApiErrorResponse> concurrentConflict(CartConcurrentUpdateException exception,
			HttpServletRequest request) {
		return response(HttpStatus.CONFLICT, "CART_CONCURRENTLY_UPDATED", exception.getMessage(),
				List.of(), request);
	}

	@ExceptionHandler({OptimisticLockingFailureException.class, DataIntegrityViolationException.class})
	ResponseEntity<ApiErrorResponse> rawPersistenceConflict(RuntimeException exception,
			HttpServletRequest request) {
		return response(HttpStatus.CONFLICT, "CART_CONCURRENTLY_UPDATED",
				"Cart was concurrently updated", List.of(), request);
	}

	@ExceptionHandler({CartConflictException.class, VariantUnavailableForCartException.class})
	ResponseEntity<ApiErrorResponse> stateConflict(RuntimeException exception, HttpServletRequest request) {
		return response(HttpStatus.CONFLICT, "CART_CONFLICT", exception.getMessage(), List.of(), request);
	}

	@ExceptionHandler(CatalogQuoteMismatchException.class)
	ResponseEntity<ApiErrorResponse> invalidCatalogQuote(CatalogQuoteMismatchException exception,
			HttpServletRequest request) {
		return response(HttpStatus.BAD_GATEWAY, "CATALOG_QUOTE_INVALID",
				"Catalog returned an invalid quote", List.of(), request);
	}

	@ExceptionHandler(CatalogQuoteUnavailableException.class)
	ResponseEntity<ApiErrorResponse> catalogUnavailable(CatalogQuoteUnavailableException exception,
			HttpServletRequest request) {
		return response(HttpStatus.SERVICE_UNAVAILABLE, "CATALOG_UNAVAILABLE",
				exception.getMessage(), List.of(), request);
	}

	@ExceptionHandler(AccessDeniedException.class)
	ResponseEntity<ApiErrorResponse> forbidden(AccessDeniedException exception, HttpServletRequest request) {
		return response(HttpStatus.FORBIDDEN, "ACCESS_DENIED",
				"You do not have permission to perform this operation", List.of(), request);
	}

	@ExceptionHandler(Exception.class)
	ResponseEntity<ApiErrorResponse> unexpected(Exception exception, HttpServletRequest request) {
		UUID correlationId = correlationId(request);
		LOGGER.error("Unhandled Cart API failure, correlationId={}", correlationId, exception);
		return response(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "An unexpected error occurred",
				List.of(), request, correlationId);
	}

	private ResponseEntity<ApiErrorResponse> response(HttpStatus status, String error, String message,
			List<FieldErrorResponse> fields, HttpServletRequest request) {
		return response(status, error, message, fields, request, correlationId(request));
	}

	private ResponseEntity<ApiErrorResponse> response(HttpStatus status, String error, String message,
			List<FieldErrorResponse> fields, HttpServletRequest request, UUID correlationId) {
		return ResponseEntity.status(status).header(CORRELATION_HEADER, correlationId.toString())
				.cacheControl(CacheControl.noStore())
				.body(new ApiErrorResponse(clock.instant(), status.value(), error, message,
						request.getRequestURI(), correlationId, fields));
	}

	private static UUID correlationId(HttpServletRequest request) {
		Object resolved = request.getAttribute(CorrelationContext.REQUEST_ATTRIBUTE);
		if (resolved instanceof UUID value) {
			return value;
		}
		String header = request.getHeader(CORRELATION_HEADER);
		if (header != null) {
			try {
				return UUID.fromString(header.strip());
			} catch (IllegalArgumentException ignored) {
				// Never reflect an invalid caller-controlled identifier.
			}
		}
		return UUID.randomUUID();
	}
}
