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

/**
 * Handler global de exceções REST do módulo Customer, restrito aos
 * controllers em {@code com.spacefit.customer.api} via
 * {@code basePackages}. Traduz exceções de domínio, aplicação e
 * infraestrutura em respostas {@link ApiErrorResponse} consistentes, sempre
 * incluindo o header {@code X-Correlation-Id} e nunca expondo stack trace ou
 * dados pessoais no corpo da resposta.
 */
@RestControllerAdvice(basePackages = "com.spacefit.customer.api")
public final class CustomerExceptionHandler {

	private static final Logger LOGGER = LoggerFactory.getLogger(CustomerExceptionHandler.class);
	private static final String INVALID_REQUEST_MESSAGE = "Request is invalid";

	private final Clock clock;

	/**
	 * Constrói o handler com o relógio usado para o timestamp das respostas
	 * de erro.
	 *
	 * @param clock relógio usado para {@link ApiErrorResponse#timestamp()}
	 */
	public CustomerExceptionHandler(Clock clock) {
		this.clock = clock;
	}

	/**
	 * Trata falhas de validação de argumentos de método anotados com
	 * {@code @Valid}, retornando os erros de campo individuais.
	 *
	 * @param exception exceção de validação capturada
	 * @param request requisição HTTP que originou o erro
	 * @return {@code 400 BAD_REQUEST} com código {@code VALIDATION_ERROR} e a
	 *     lista de erros de campo
	 */
	@ExceptionHandler(MethodArgumentNotValidException.class)
	ResponseEntity<ApiErrorResponse> validation(MethodArgumentNotValidException exception,
			HttpServletRequest request) {
		List<FieldErrorResponse> fields = exception.getBindingResult().getFieldErrors().stream()
				.map(error -> new FieldErrorResponse(error.getField(), error.getDefaultMessage())).toList();
		return response(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", INVALID_REQUEST_MESSAGE, fields, request);
	}

	/**
	 * Trata requisições malformadas: corpo JSON ilegível, violação de
	 * constraint de parâmetro, falha de validação de método handler ou tipo
	 * de argumento incompatível.
	 *
	 * @param exception exceção capturada
	 * @param request requisição HTTP que originou o erro
	 * @return {@code 400 BAD_REQUEST} com código {@code INVALID_REQUEST}
	 */
	@ExceptionHandler({HttpMessageNotReadableException.class, ConstraintViolationException.class,
			HandlerMethodValidationException.class, MethodArgumentTypeMismatchException.class})
	ResponseEntity<ApiErrorResponse> malformed(Exception exception, HttpServletRequest request) {
		return response(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", INVALID_REQUEST_MESSAGE, List.of(), request);
	}

	/**
	 * Trata violações de invariantes de domínio.
	 *
	 * @param exception exceção de validação de domínio capturada
	 * @param request requisição HTTP que originou o erro
	 * @return {@code 400 BAD_REQUEST} com código {@code VALIDATION_ERROR}
	 */
	@ExceptionHandler(DomainValidationException.class)
	ResponseEntity<ApiErrorResponse> domainValidation(DomainValidationException exception,
			HttpServletRequest request) {
		return response(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", exception.getMessage(), List.of(), request);
	}

	/**
	 * Trata a ausência de ator autenticado no contexto da requisição.
	 *
	 * @param exception exceção de autenticação ausente capturada
	 * @param request requisição HTTP que originou o erro
	 * @return {@code 401 UNAUTHORIZED} com código {@code UNAUTHENTICATED}
	 */
	@ExceptionHandler(UnauthenticatedCustomerException.class)
	ResponseEntity<ApiErrorResponse> unauthenticated(UnauthenticatedCustomerException exception,
			HttpServletRequest request) {
		return response(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", exception.getMessage(), List.of(), request);
	}

	/**
	 * Trata a ausência da authority exigida pela operação solicitada.
	 *
	 * @param exception exceção de acesso negado capturada
	 * @param request requisição HTTP que originou o erro
	 * @return {@code 403 FORBIDDEN} com código {@code ACCESS_DENIED}
	 */
	@ExceptionHandler(CustomerAccessDeniedException.class)
	ResponseEntity<ApiErrorResponse> forbidden(CustomerAccessDeniedException exception,
			HttpServletRequest request) {
		return response(HttpStatus.FORBIDDEN, "ACCESS_DENIED",
				"You do not have permission to perform this operation", List.of(), request);
	}

	/**
	 * Trata a ausência de um Customer para o identificador ou contexto
	 * solicitado.
	 *
	 * @param exception exceção de cliente não encontrado capturada
	 * @param request requisição HTTP que originou o erro
	 * @return {@code 404 NOT_FOUND} com código {@code CUSTOMER_NOT_FOUND}
	 */
	@ExceptionHandler(CustomerNotFoundException.class)
	ResponseEntity<ApiErrorResponse> customerNotFound(CustomerNotFoundException exception,
			HttpServletRequest request) {
		return response(HttpStatus.NOT_FOUND, "CUSTOMER_NOT_FOUND", exception.getMessage(), List.of(), request);
	}

	/**
	 * Trata a ausência de um endereço para o identificador solicitado.
	 *
	 * @param exception exceção de endereço não encontrado capturada
	 * @param request requisição HTTP que originou o erro
	 * @return {@code 404 NOT_FOUND} com código {@code ADDRESS_NOT_FOUND}
	 */
	@ExceptionHandler(AddressNotFoundException.class)
	ResponseEntity<ApiErrorResponse> addressNotFound(AddressNotFoundException exception,
			HttpServletRequest request) {
		return response(HttpStatus.NOT_FOUND, "ADDRESS_NOT_FOUND", exception.getMessage(), List.of(), request);
	}

	/**
	 * Trata a tentativa de acesso a um endereço pertencente a outro Customer,
	 * traduzindo-a para o mesmo código de "não encontrado" retornado quando o
	 * endereço simplesmente não existe, prevenindo IDOR por enumeração.
	 *
	 * @param exception exceção de violação de ownership capturada
	 * @param request requisição HTTP que originou o erro
	 * @return {@code 404 NOT_FOUND} com código {@code ADDRESS_NOT_FOUND}
	 */
	@ExceptionHandler(AddressOwnershipException.class)
	ResponseEntity<ApiErrorResponse> foreignAddress(AddressOwnershipException exception,
			HttpServletRequest request) {
		return response(HttpStatus.NOT_FOUND, "ADDRESS_NOT_FOUND", "Address not found", List.of(), request);
	}

	/**
	 * Trata o conflito de cadastro quando já existe um Customer incompatível
	 * para o {@code userId} informado.
	 *
	 * @param exception exceção de cliente já existente capturada
	 * @param request requisição HTTP que originou o erro
	 * @return {@code 409 CONFLICT} com código {@code CUSTOMER_ALREADY_EXISTS}
	 */
	@ExceptionHandler(CustomerAlreadyExistsException.class)
	ResponseEntity<ApiErrorResponse> customerConflict(CustomerAlreadyExistsException exception,
			HttpServletRequest request) {
		return response(HttpStatus.CONFLICT, "CUSTOMER_ALREADY_EXISTS", exception.getMessage(), List.of(), request);
	}

	/**
	 * Trata a tentativa de checkout por um Customer inativo.
	 *
	 * @param exception exceção de cliente inativo capturada
	 * @param request requisição HTTP que originou o erro
	 * @return {@code 409 CONFLICT} com código {@code CUSTOMER_INACTIVE}
	 */
	@ExceptionHandler(InactiveCustomerException.class)
	ResponseEntity<ApiErrorResponse> inactiveCustomer(InactiveCustomerException exception,
			HttpServletRequest request) {
		return response(HttpStatus.CONFLICT, "CUSTOMER_INACTIVE", exception.getMessage(), List.of(), request);
	}

	/**
	 * Trata conflitos de persistência: falha de optimistic locking ou
	 * violação de integridade de dados detectada pelo banco.
	 *
	 * @param exception exceção de conflito de persistência capturada
	 * @param request requisição HTTP que originou o erro
	 * @return {@code 409 CONFLICT} com código {@code CUSTOMER_CONFLICT}
	 */
	@ExceptionHandler({OptimisticLockingFailureException.class, DataIntegrityViolationException.class})
	ResponseEntity<ApiErrorResponse> persistenceConflict(RuntimeException exception,
			HttpServletRequest request) {
		return response(HttpStatus.CONFLICT, "CUSTOMER_CONFLICT",
				"Customer data was concurrently modified", List.of(), request);
	}

	/**
	 * Trata qualquer exceção não mapeada explicitamente, registrando o
	 * correlationId e o stack trace técnico em log, sem expor DTOs ou dados
	 * pessoais.
	 *
	 * @param exception exceção não mapeada capturada
	 * @param request requisição HTTP que originou o erro
	 * @return {@code 500 INTERNAL_SERVER_ERROR} com código {@code INTERNAL_ERROR}
	 */
	@ExceptionHandler(Exception.class)
	ResponseEntity<ApiErrorResponse> unexpected(Exception exception, HttpServletRequest request) {
		UUID correlationId = correlationId(request);
		LOGGER.error("Unhandled Customer API failure, correlationId={}", correlationId, exception);
		return response(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "An unexpected error occurred",
				List.of(), request, correlationId);
	}

	/**
	 * Constrói a resposta de erro resolvendo o correlationId a partir do
	 * contexto da requisição.
	 *
	 * @param status status HTTP da resposta
	 * @param error código de erro estável
	 * @param message mensagem descritiva do erro
	 * @param fieldErrors erros de campo específicos, vazio quando não aplicável
	 * @param request requisição HTTP que originou o erro
	 * @return a resposta de erro construída
	 */
	private ResponseEntity<ApiErrorResponse> response(HttpStatus status, String error, String message,
			List<FieldErrorResponse> fieldErrors, HttpServletRequest request) {
		return response(status, error, message, fieldErrors, request, correlationId(request));
	}

	/**
	 * Constrói a resposta de erro com o correlationId já resolvido,
	 * incluindo-o também no header {@code X-Correlation-Id}.
	 *
	 * @param status status HTTP da resposta
	 * @param error código de erro estável
	 * @param message mensagem descritiva do erro
	 * @param fieldErrors erros de campo específicos, vazio quando não aplicável
	 * @param request requisição HTTP que originou o erro
	 * @param correlationId identificador de correlação já resolvido
	 * @return a resposta de erro construída
	 */
	private ResponseEntity<ApiErrorResponse> response(HttpStatus status, String error, String message,
			List<FieldErrorResponse> fieldErrors, HttpServletRequest request, UUID correlationId) {
		ApiErrorResponse body = new ApiErrorResponse(clock.instant(), status.value(), error, message,
				request.getRequestURI(), correlationId, fieldErrors);
		return ResponseEntity.status(status)
				.header(CustomerCorrelationId.HEADER_NAME, correlationId.toString())
				.body(body);
	}

	/**
	 * Resolve o identificador de correlação da requisição, priorizando o
	 * atributo já resolvido pelo filtro de correlação, depois o header
	 * {@code X-Correlation-Id}, e por fim gerando um novo identificador
	 * aleatório se nenhum estiver disponível ou for inválido.
	 *
	 * @param request requisição HTTP em processamento
	 * @return o identificador de correlação resolvido
	 */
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
