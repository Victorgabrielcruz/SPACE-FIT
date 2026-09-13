package com.spacefit.storefrontcontent.api.common;

import com.spacefit.shared.CorrelationContext;
import com.spacefit.storefrontcontent.application.ContentVersionConflictException;
import com.spacefit.storefrontcontent.application.InactiveCatalogReferenceException;
import com.spacefit.storefrontcontent.application.InvalidMediaContentException;
import com.spacefit.storefrontcontent.application.MediaTooLargeException;
import com.spacefit.storefrontcontent.application.StorefrontContentNotFoundException;
import com.spacefit.storefrontcontent.application.StorefrontMediaStorageException;
import com.spacefit.storefrontcontent.domain.ContentPublicationStateException;
import com.spacefit.storefrontcontent.domain.DomainValidationException;
import com.spacefit.storefrontcontent.domain.categoryspotlight.DuplicateFeaturedCategoryException;
import com.spacefit.storefrontcontent.domain.media.StorefrontMediaInUseException;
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
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.bind.ServletRequestBindingException;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

/** Converte exceções conhecidas do módulo em respostas HTTP estáveis e seguras. */
@RestControllerAdvice(basePackages = "com.spacefit.storefrontcontent.api")
public final class StorefrontContentExceptionHandler {

	private static final Logger LOGGER = LoggerFactory.getLogger(StorefrontContentExceptionHandler.class);
	private static final String CORRELATION_HEADER = "X-Correlation-ID";
	private final Clock clock;

	/** Cria o controller e injeta os casos de uso necessários para atender suas rotas. */
	public StorefrontContentExceptionHandler(Clock clock) { this.clock = clock; }

	/** Consolida erros de validação de campos em uma resposta HTTP 400. */
	@ExceptionHandler(MethodArgumentNotValidException.class)
	ResponseEntity<ApiErrorResponse> validation(MethodArgumentNotValidException exception,
			HttpServletRequest request) {
		List<FieldErrorResponse> fields = exception.getBindingResult().getFieldErrors().stream()
				.map(error -> new FieldErrorResponse(error.getField(), error.getDefaultMessage())).toList();
		return response(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Request is invalid", fields, request);
	}

	/** Mapeia requisições malformadas ou incompatíveis para o contrato HTTP 400. */
	@ExceptionHandler({HttpMessageNotReadableException.class, ConstraintViolationException.class,
			HandlerMethodValidationException.class, MethodArgumentTypeMismatchException.class,
			ServletRequestBindingException.class, MissingServletRequestPartException.class})
	ResponseEntity<ApiErrorResponse> malformed(Exception exception, HttpServletRequest request) {
		return response(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "Request is invalid", List.of(), request);
	}

	/** Executa a operação HTTP {@code invalidDomain} deste contrato. */
	@ExceptionHandler({DomainValidationException.class, InvalidMediaContentException.class})
	ResponseEntity<ApiErrorResponse> invalidDomain(RuntimeException exception, HttpServletRequest request) {
		return response(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", exception.getMessage(), List.of(), request);
	}

	/** Executa a operação HTTP {@code tooLarge} deste contrato. */
	@ExceptionHandler({MaxUploadSizeExceededException.class, MediaTooLargeException.class})
	ResponseEntity<ApiErrorResponse> tooLarge(Exception exception,
			HttpServletRequest request) {
		return response(HttpStatus.PAYLOAD_TOO_LARGE, "MEDIA_TOO_LARGE",
				"Media file exceeds the maximum allowed size", List.of(), request);
	}

	/** Executa a operação HTTP {@code notFound} deste contrato. */
	@ExceptionHandler(StorefrontContentNotFoundException.class)
	ResponseEntity<ApiErrorResponse> notFound(StorefrontContentNotFoundException exception,
			HttpServletRequest request) {
		return response(HttpStatus.NOT_FOUND, "STOREFRONT_CONTENT_NOT_FOUND",
				exception.getMessage(), List.of(), request);
	}

	/** Mapeia conflitos de versão, estado, referência e integridade para HTTP 409. */
	@ExceptionHandler({ContentVersionConflictException.class, ContentPublicationStateException.class,
			InactiveCatalogReferenceException.class, DuplicateFeaturedCategoryException.class,
			StorefrontMediaInUseException.class, OptimisticLockingFailureException.class,
			DataIntegrityViolationException.class})
	ResponseEntity<ApiErrorResponse> conflict(RuntimeException exception, HttpServletRequest request) {
		String message = exception instanceof DataIntegrityViolationException
				|| exception instanceof OptimisticLockingFailureException
				? "Storefront content was changed concurrently" : exception.getMessage();
		return response(HttpStatus.CONFLICT, "STOREFRONT_CONTENT_CONFLICT", message, List.of(), request);
	}

	/** Executa a operação HTTP {@code storage} deste contrato. */
	@ExceptionHandler(StorefrontMediaStorageException.class)
	ResponseEntity<ApiErrorResponse> storage(StorefrontMediaStorageException exception,
			HttpServletRequest request) {
		return response(HttpStatus.SERVICE_UNAVAILABLE, "MEDIA_STORAGE_UNAVAILABLE",
				"Storefront media storage is temporarily unavailable", List.of(), request);
	}

	/** Executa a operação HTTP {@code forbidden} deste contrato. */
	@ExceptionHandler(AccessDeniedException.class)
	ResponseEntity<ApiErrorResponse> forbidden(AccessDeniedException exception, HttpServletRequest request) {
		return response(HttpStatus.FORBIDDEN, "ACCESS_DENIED",
				"You do not have permission to perform this operation", List.of(), request);
	}

	/** Executa a operação HTTP {@code unexpected} deste contrato. */
	@ExceptionHandler(Exception.class)
	ResponseEntity<ApiErrorResponse> unexpected(Exception exception, HttpServletRequest request) {
		UUID correlationId = correlationId(request);
		LOGGER.error("Unhandled Storefront Content API failure, correlationId={}, failureType={}",
				correlationId, exception.getClass().getSimpleName());
		return response(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "An unexpected error occurred",
				List.of(), request, correlationId);
	}

	/** Executa a operação HTTP {@code response} deste contrato. */
	private ResponseEntity<ApiErrorResponse> response(HttpStatus status, String error, String message,
			List<FieldErrorResponse> fields, HttpServletRequest request) {
		return response(status, error, message, fields, request, correlationId(request));
	}

	/** Executa a operação HTTP {@code response} deste contrato. */
	private ResponseEntity<ApiErrorResponse> response(HttpStatus status, String error, String message,
			List<FieldErrorResponse> fields, HttpServletRequest request, UUID correlationId) {
		return ResponseEntity.status(status).header(CORRELATION_HEADER, correlationId.toString())
				.body(new ApiErrorResponse(clock.instant(), status.value(), error, message,
						request.getRequestURI(), correlationId, fields));
	}

	/** Executa a operação HTTP {@code correlationId} deste contrato. */
	private static UUID correlationId(HttpServletRequest request) {
		Object resolved = request.getAttribute(CorrelationContext.REQUEST_ATTRIBUTE);
		if (resolved instanceof UUID value) return value;
		String header = request.getHeader(CORRELATION_HEADER);
		if (header != null) {
			try { return UUID.fromString(header.strip()); }
			catch (IllegalArgumentException ignored) { /* Never reflect caller-controlled invalid data. */ }
		}
		return UUID.randomUUID();
	}
}
