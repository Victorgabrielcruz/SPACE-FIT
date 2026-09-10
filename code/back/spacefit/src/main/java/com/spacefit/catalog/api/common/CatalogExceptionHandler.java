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

/**
 * Manipulador global de exceções da camada REST do catálogo (endpoints em
 * {@code com.spacefit.catalog.api}).
 *
 * <p>Traduz exceções lançadas pelas camadas de aplicação e domínio do catálogo em
 * respostas HTTP de erro padronizadas no formato {@link ApiErrorResponse}, sempre
 * incluindo o cabeçalho de correlação {@code X-Correlation-ID} na resposta, seja
 * ele reaproveitado da requisição de entrada ou gerado neste manipulador.</p>
 */
@RestControllerAdvice(basePackages = "com.spacefit.catalog.api")
public final class CatalogExceptionHandler {

	private static final Logger LOGGER = LoggerFactory.getLogger(CatalogExceptionHandler.class);
	private static final String CORRELATION_HEADER = "X-Correlation-ID";
	private final Clock clock;

	/** @param clock relógio usado no timestamp das respostas de erro */
	public CatalogExceptionHandler(Clock clock) {
		this.clock = clock;
	}

	/**
	 * Trata falhas de validação de argumentos de método anotados com {@code @Valid}.
	 * Mapeia para {@code 400 Bad Request}, retornando em {@link ApiErrorResponse} a
	 * lista de erros por campo extraída do {@code BindingResult}.
	 *
	 * @param exception exceção de validação lançada pelo Spring MVC
	 * @param request requisição HTTP que originou a falha de validação
	 * @return resposta HTTP 400 contendo o corpo de erro padronizado com os erros de campo
	 */
	@ExceptionHandler(MethodArgumentNotValidException.class)
	ResponseEntity<ApiErrorResponse> validation(MethodArgumentNotValidException exception,
			HttpServletRequest request) {
		List<FieldErrorResponse> fields = exception.getBindingResult().getFieldErrors().stream()
				.map(error -> new FieldErrorResponse(error.getField(), error.getDefaultMessage())).toList();
		return response(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Request is invalid", fields, request);
	}

	/**
	 * Trata requisições malformadas: corpo ilegível, violações de restrições de
	 * validação, falhas de validação de parâmetros de método e incompatibilidade de
	 * tipo de argumento. Mapeia para {@code 400 Bad Request}.
	 *
	 * @param exception exceção que indica que a requisição é inválida
	 * @param request requisição HTTP que originou a falha
	 * @return resposta HTTP 400 contendo o corpo de erro padronizado
	 */
	@ExceptionHandler({HttpMessageNotReadableException.class, ConstraintViolationException.class,
			HandlerMethodValidationException.class, MethodArgumentTypeMismatchException.class})
	ResponseEntity<ApiErrorResponse> malformed(Exception exception, HttpServletRequest request) {
		return response(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "Request is invalid", List.of(), request);
	}

	/**
	 * Trata violações de regras de validação do domínio do catálogo. Mapeia para
	 * {@code 400 Bad Request}.
	 *
	 * @param exception exceção de validação lançada pela camada de domínio
	 * @param request requisição HTTP que originou a falha
	 * @return resposta HTTP 400 contendo o corpo de erro padronizado
	 */
	@ExceptionHandler(DomainValidationException.class)
	ResponseEntity<ApiErrorResponse> invalidDomain(DomainValidationException exception, HttpServletRequest request) {
		return response(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", exception.getMessage(), List.of(), request);
	}

	/**
	 * Trata falhas de upload de imagem de produto: conteúdo inválido ou tamanho de
	 * arquivo acima do limite permitido. Mapeia para {@code 400 Bad Request}.
	 *
	 * @param exception exceção que indica que o upload de imagem é inválido
	 * @param request requisição HTTP que originou a falha
	 * @return resposta HTTP 400 contendo o corpo de erro padronizado
	 */
	@ExceptionHandler({InvalidImageUploadException.class, MaxUploadSizeExceededException.class})
	ResponseEntity<ApiErrorResponse> invalidImage(Exception exception, HttpServletRequest request) {
		String message = exception instanceof MaxUploadSizeExceededException
				? "Image file exceeds the maximum allowed size" : exception.getMessage();
		return response(HttpStatus.BAD_REQUEST, "INVALID_IMAGE_UPLOAD", message, List.of(), request);
	}

	/**
	 * Trata falhas de comunicação com o armazenamento de imagens do catálogo.
	 * Mapeia para {@code 503 Service Unavailable}.
	 *
	 * @param exception exceção que indica indisponibilidade do armazenamento de imagens
	 * @param request requisição HTTP que originou a falha
	 * @return resposta HTTP 503 contendo o corpo de erro padronizado
	 */
	@ExceptionHandler(CatalogImageStorageException.class)
	ResponseEntity<ApiErrorResponse> imageStorageUnavailable(CatalogImageStorageException exception,
			HttpServletRequest request) {
		return response(HttpStatus.SERVICE_UNAVAILABLE, "IMAGE_STORAGE_UNAVAILABLE",
				"Image storage is temporarily unavailable", List.of(), request);
	}

	/**
	 * Trata acessos a recursos do catálogo (produtos, categorias, imagens etc.) que
	 * não existem ou não estão disponíveis. Mapeia para {@code 404 Not Found}.
	 *
	 * @param exception exceção que indica que o recurso do catálogo não foi encontrado
	 * @param request requisição HTTP que originou a falha
	 * @return resposta HTTP 404 contendo o corpo de erro padronizado
	 */
	@ExceptionHandler(CatalogResourceNotFoundException.class)
	ResponseEntity<ApiErrorResponse> notFound(CatalogResourceNotFoundException exception,
			HttpServletRequest request) {
		return response(HttpStatus.NOT_FOUND, "CATALOG_RESOURCE_NOT_FOUND", exception.getMessage(), List.of(), request);
	}

	/**
	 * Trata conflitos do catálogo: valores duplicados, conflitos de domínio, falhas
	 * de bloqueio otimista e violações de integridade de dados. Mapeia para
	 * {@code 409 Conflict}.
	 *
	 * @param exception exceção que indica um conflito ao processar a requisição
	 * @param request requisição HTTP que originou o conflito
	 * @return resposta HTTP 409 contendo o corpo de erro padronizado
	 */
	@ExceptionHandler({DuplicateCatalogValueException.class, CatalogConflictException.class,
			OptimisticLockingFailureException.class, DataIntegrityViolationException.class})
	ResponseEntity<ApiErrorResponse> conflict(RuntimeException exception, HttpServletRequest request) {
		return response(HttpStatus.CONFLICT, "CATALOG_CONFLICT", exception.getMessage(), List.of(), request);
	}

	/**
	 * Trata tentativas de acesso a operações do catálogo sem a permissão necessária.
	 * Mapeia para {@code 403 Forbidden}.
	 *
	 * @param exception exceção que indica que o acesso foi negado
	 * @param request requisição HTTP que originou a falha
	 * @return resposta HTTP 403 contendo o corpo de erro padronizado
	 */
	@ExceptionHandler(AccessDeniedException.class)
	ResponseEntity<ApiErrorResponse> forbidden(AccessDeniedException exception, HttpServletRequest request) {
		return response(HttpStatus.FORBIDDEN, "ACCESS_DENIED",
				"You do not have permission to perform this operation", List.of(), request);
	}

	/**
	 * Trata qualquer exceção não coberta pelos demais manipuladores. Registra a
	 * falha em log com o identificador de correlação e mapeia para
	 * {@code 500 Internal Server Error}.
	 *
	 * @param exception exceção inesperada capturada pelo manipulador
	 * @param request requisição HTTP que originou a falha
	 * @return resposta HTTP 500 contendo o corpo de erro padronizado
	 */
	@ExceptionHandler(Exception.class)
	ResponseEntity<ApiErrorResponse> unexpected(Exception exception, HttpServletRequest request) {
		UUID correlationId = correlationId(request);
		LOGGER.error("Unhandled Catalog API failure, correlationId={}", correlationId, exception);
		return response(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "An unexpected error occurred",
				List.of(), request, correlationId);
	}

	/**
	 * Monta a resposta HTTP de erro padronizada, resolvendo o identificador de
	 * correlação da requisição atual.
	 *
	 * @param status código de status HTTP a ser retornado
	 * @param error código curto que identifica a categoria do erro
	 * @param message mensagem descritiva do erro
	 * @param fields lista de erros de validação por campo, vazia quando não aplicável
	 * @param request requisição HTTP que originou o erro
	 * @return resposta HTTP com o corpo de erro padronizado e o cabeçalho de correlação
	 */
	private ResponseEntity<ApiErrorResponse> response(HttpStatus status, String error, String message,
			List<FieldErrorResponse> fields, HttpServletRequest request) {
		return response(status, error, message, fields, request, correlationId(request));
	}

	/**
	 * Monta a resposta HTTP de erro padronizada usando um identificador de
	 * correlação já resolvido.
	 *
	 * @param status código de status HTTP a ser retornado
	 * @param error código curto que identifica a categoria do erro
	 * @param message mensagem descritiva do erro
	 * @param fields lista de erros de validação por campo, vazia quando não aplicável
	 * @param request requisição HTTP que originou o erro
	 * @param correlationId identificador de correlação a ser incluído na resposta
	 * @return resposta HTTP com o corpo de erro padronizado e o cabeçalho de correlação
	 */
	private ResponseEntity<ApiErrorResponse> response(HttpStatus status, String error, String message,
			List<FieldErrorResponse> fields, HttpServletRequest request, UUID correlationId) {
		return ResponseEntity.status(status).header(CORRELATION_HEADER, correlationId.toString())
				.body(new ApiErrorResponse(clock.instant(), status.value(), error, message,
						request.getRequestURI(), correlationId, fields));
	}

	/**
	 * Resolve o identificador de correlação da requisição, reaproveitando o valor
	 * já associado ao atributo de requisição ou o cabeçalho {@code X-Correlation-ID}
	 * quando presente e válido, ou gerando um novo identificador caso contrário.
	 *
	 * @param request requisição HTTP em processamento
	 * @return identificador de correlação a ser usado na resposta de erro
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
