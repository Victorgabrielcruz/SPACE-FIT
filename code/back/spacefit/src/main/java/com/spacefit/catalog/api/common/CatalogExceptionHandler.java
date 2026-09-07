package com.spacefit.catalog.api.common;

import com.spacefit.catalog.application.CatalogResourceNotFoundException;
import com.spacefit.catalog.application.CatalogImageStorageException;
import com.spacefit.catalog.application.InvalidImageUploadException;
import com.spacefit.catalog.application.DuplicateCatalogValueException;
import com.spacefit.catalog.domain.CatalogConflictException;
import com.spacefit.catalog.domain.DomainValidationException;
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
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

@RestControllerAdvice(basePackages = "com.spacefit.catalog.api")
public final class CatalogExceptionHandler {

	private static final Logger LOGGER = LoggerFactory.getLogger(CatalogExceptionHandler.class);
	private static final String CORRELATION_HEADER = "X-Correlation-ID";
	private final Clock clock;

	public CatalogExceptionHandler(Clock clock) {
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
	ResponseEntity<ApiErrorResponse> invalidDomain(DomainValidationException exception, HttpServletRequest request) {
		return response(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", exception.getMessage(), List.of(), request);
	}

	@ExceptionHandler({InvalidImageUploadException.class, MaxUploadSizeExceededException.class})
	ResponseEntity<ApiErrorResponse> invalidImage(Exception exception, HttpServletRequest request) {
		String message = exception instanceof MaxUploadSizeExceededException
				? "Image file exceeds the maximum allowed size" : exception.getMessage();
		return response(HttpStatus.BAD_REQUEST, "INVALID_IMAGE_UPLOAD", message, List.of(), request);
	}

	@ExceptionHandler(CatalogImageStorageException.class)
	ResponseEntity<ApiErrorResponse> imageStorageUnavailable(CatalogImageStorageException exception,
			HttpServletRequest request) {
		return response(HttpStatus.SERVICE_UNAVAILABLE, "IMAGE_STORAGE_UNAVAILABLE",
				"Image storage is temporarily unavailable", List.of(), request);
	}

	@ExceptionHandler(CatalogResourceNotFoundException.class)
	ResponseEntity<ApiErrorResponse> notFound(CatalogResourceNotFoundException exception,
			HttpServletRequest request) {
		return response(HttpStatus.NOT_FOUND, "CATALOG_RESOURCE_NOT_FOUND", exception.getMessage(), List.of(), request);
	}

	@ExceptionHandler({DuplicateCatalogValueException.class, CatalogConflictException.class,
			OptimisticLockingFailureException.class, DataIntegrityViolationException.class})
	ResponseEntity<ApiErrorResponse> conflict(RuntimeException exception, HttpServletRequest request) {
		return response(HttpStatus.CONFLICT, "CATALOG_CONFLICT", exception.getMessage(), List.of(), request);
	}

	@ExceptionHandler(AccessDeniedException.class)
	ResponseEntity<ApiErrorResponse> forbidden(AccessDeniedException exception, HttpServletRequest request) {
		return response(HttpStatus.FORBIDDEN, "ACCESS_DENIED",
				"You do not have permission to perform this operation", List.of(), request);
	}

	@ExceptionHandler(Exception.class)
	ResponseEntity<ApiErrorResponse> unexpected(Exception exception, HttpServletRequest request) {
		UUID correlationId = correlationId(request);
		LOGGER.error("Unhandled Catalog API failure, correlationId={}", correlationId, exception);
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
