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

/** Traduz falhas do Cart em respostas HTTP seguras, estáveis e correlacionáveis. */
@RestControllerAdvice(basePackages = "com.spacefit.cart.api")
public final class CartExceptionHandler {

	/** Cabeçalho HTTP que transporta o identificador de correlação. */
	public static final String CORRELATION_HEADER = "X-Correlation-ID";
	private static final Logger LOGGER = LoggerFactory.getLogger(CartExceptionHandler.class);
	private final Clock clock;

	/** @param clock relógio usado nos envelopes de erro */
	public CartExceptionHandler(Clock clock) {
		this.clock = clock;
	}

	/** Converte violações Bean Validation do corpo em erro 400 com detalhes de campos. */
	@ExceptionHandler(MethodArgumentNotValidException.class)
	ResponseEntity<ApiErrorResponse> validation(MethodArgumentNotValidException exception,
			HttpServletRequest request) {
		List<FieldErrorResponse> fields = exception.getBindingResult().getFieldErrors().stream()
				.map(error -> new FieldErrorResponse(error.getField(), error.getDefaultMessage())).toList();
		return response(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Request is invalid", fields, request);
	}

	/** Converte JSON inválido, tipos incorretos e violações de parâmetros em erro 400. */
	@ExceptionHandler({HttpMessageNotReadableException.class, ConstraintViolationException.class,
			HandlerMethodValidationException.class, MethodArgumentTypeMismatchException.class})
	ResponseEntity<ApiErrorResponse> malformed(Exception exception, HttpServletRequest request) {
		return response(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "Request is invalid", List.of(), request);
	}

	/** Converte violações de invariantes de entrada em erro 400. */
	@ExceptionHandler(DomainValidationException.class)
	ResponseEntity<ApiErrorResponse> invalidDomain(DomainValidationException exception,
			HttpServletRequest request) {
		return response(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", exception.getMessage(), List.of(), request);
	}

	/** Converte ausência de sessão autenticada em erro 401. */
	@ExceptionHandler(UnauthenticatedCartException.class)
	ResponseEntity<ApiErrorResponse> unauthenticated(UnauthenticatedCartException exception,
			HttpServletRequest request) {
		return response(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", exception.getMessage(), List.of(), request);
	}

	/** Oculta diferenças entre ausência, propriedade e recursos de módulos dependentes. */
	@ExceptionHandler({CartItemNotFoundException.class, CartNotFoundException.class,
			ActiveCartNotFoundException.class, CartOwnershipException.class,
			CatalogItemNotFoundException.class})
	ResponseEntity<ApiErrorResponse> notFound(RuntimeException exception, HttpServletRequest request) {
		return response(HttpStatus.NOT_FOUND, "CART_RESOURCE_NOT_FOUND", "Cart resource not found",
				List.of(), request);
	}

	/** Converte divergência explícita de versão em conflito 409. */
	@ExceptionHandler(CartConcurrentUpdateException.class)
	ResponseEntity<ApiErrorResponse> concurrentConflict(CartConcurrentUpdateException exception,
			HttpServletRequest request) {
		return response(HttpStatus.CONFLICT, "CART_CONCURRENTLY_UPDATED", exception.getMessage(),
				List.of(), request);
	}

	/** Converte conflitos crus de persistência que escapem do adaptador em erro 409. */
	@ExceptionHandler({OptimisticLockingFailureException.class, DataIntegrityViolationException.class})
	ResponseEntity<ApiErrorResponse> rawPersistenceConflict(RuntimeException exception,
			HttpServletRequest request) {
		return response(HttpStatus.CONFLICT, "CART_CONCURRENTLY_UPDATED",
				"Cart was concurrently updated", List.of(), request);
	}

	/** Converte conflito de estado ou indisponibilidade comercial em erro 409. */
	@ExceptionHandler({CartConflictException.class, VariantUnavailableForCartException.class})
	ResponseEntity<ApiErrorResponse> stateConflict(RuntimeException exception, HttpServletRequest request) {
		return response(HttpStatus.CONFLICT, "CART_CONFLICT", exception.getMessage(), List.of(), request);
	}

	/** Converte violação do contrato de cotação em erro 502. */
	@ExceptionHandler(CatalogQuoteMismatchException.class)
	ResponseEntity<ApiErrorResponse> invalidCatalogQuote(CatalogQuoteMismatchException exception,
			HttpServletRequest request) {
		return response(HttpStatus.BAD_GATEWAY, "CATALOG_QUOTE_INVALID",
				"Catalog returned an invalid quote", List.of(), request);
	}

	/** Converte indisponibilidade temporária do Catalog em erro 503. */
	@ExceptionHandler(CatalogQuoteUnavailableException.class)
	ResponseEntity<ApiErrorResponse> catalogUnavailable(CatalogQuoteUnavailableException exception,
			HttpServletRequest request) {
		return response(HttpStatus.SERVICE_UNAVAILABLE, "CATALOG_UNAVAILABLE",
				exception.getMessage(), List.of(), request);
	}

	/** Converte falta de autoridade em erro 403 sem expor detalhes internos. */
	@ExceptionHandler(AccessDeniedException.class)
	ResponseEntity<ApiErrorResponse> forbidden(AccessDeniedException exception, HttpServletRequest request) {
		return response(HttpStatus.FORBIDDEN, "ACCESS_DENIED",
				"You do not have permission to perform this operation", List.of(), request);
	}

	/** Registra falhas inesperadas e devolve mensagem genérica com correlação. */
	@ExceptionHandler(Exception.class)
	ResponseEntity<ApiErrorResponse> unexpected(Exception exception, HttpServletRequest request) {
		UUID correlationId = correlationId(request);
		LOGGER.error("Unhandled Cart API failure, correlationId={}", correlationId, exception);
		return response(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "An unexpected error occurred",
				List.of(), request, correlationId);
	}

	/** Monta uma resposta usando o identificador de correlação resolvido da requisição. */
	private ResponseEntity<ApiErrorResponse> response(HttpStatus status, String error, String message,
			List<FieldErrorResponse> fields, HttpServletRequest request) {
		return response(status, error, message, fields, request, correlationId(request));
	}

	/** Monta o envelope final, inclui o cabeçalho de correlação e desabilita cache. */
	private ResponseEntity<ApiErrorResponse> response(HttpStatus status, String error, String message,
			List<FieldErrorResponse> fields, HttpServletRequest request, UUID correlationId) {
		return ResponseEntity.status(status).header(CORRELATION_HEADER, correlationId.toString())
				.cacheControl(CacheControl.noStore())
				.body(new ApiErrorResponse(clock.instant(), status.value(), error, message,
						request.getRequestURI(), correlationId, fields));
	}

	/**
	 * Reutiliza a correlação resolvida pelo filtro, aceita cabeçalho UUID válido ou cria uma nova.
	 */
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
