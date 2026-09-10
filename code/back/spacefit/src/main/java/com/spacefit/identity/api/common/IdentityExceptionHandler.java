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

/**
 * Manipulador global de exceções (exception handler) para todos os controllers REST do módulo
 * {@code identity}, responsável por traduzir exceções de domínio, aplicação e validação em
 * respostas HTTP padronizadas, no formato {@link ApiErrorResponse}.
 *
 * <p>Aplica-se apenas aos controllers do pacote {@code com.spacefit.identity.api}, garantindo que
 * respostas de erro de autenticação, autorização, validação e conflitos de negócio sigam um
 * contrato consistente para os clientes da API.</p>
 */
@RestControllerAdvice(basePackages = "com.spacefit.identity.api")
public final class IdentityExceptionHandler {

	private static final Logger LOGGER = LoggerFactory.getLogger(IdentityExceptionHandler.class);
	private static final String GENERIC_BAD_REQUEST = "Request is invalid";

	private final Clock clock;

	/**
	 * Cria o manipulador de exceções injetando o relógio usado para carimbar o instante do erro.
	 *
	 * @param clock relógio utilizado para gerar o {@code timestamp} das respostas de erro
	 */
	public IdentityExceptionHandler(Clock clock) {
		this.clock = clock;
	}

	/**
	 * Trata falhas de validação de argumentos de método anotados com {@code @Valid}/{@code @Validated}
	 * (por exemplo, corpo de requisição inválido segundo as anotações de bean validation).
	 *
	 * @param exception exceção lançada pelo Spring contendo os erros de validação por campo
	 * @param request requisição HTTP que originou o erro, usada para extrair o caminho acessado
	 * @return {@link ResponseEntity} com {@link ApiErrorResponse} detalhando os erros de campo;
	 *         resposta HTTP 400 (Bad Request) com código de erro {@code VALIDATION_ERROR}
	 */
	@ExceptionHandler(MethodArgumentNotValidException.class)
	ResponseEntity<ApiErrorResponse> validation(MethodArgumentNotValidException exception,
			HttpServletRequest request) {
		List<FieldErrorResponse> fields = exception.getBindingResult().getFieldErrors().stream()
				.map(error -> new FieldErrorResponse(error.getField(), error.getDefaultMessage()))
				.toList();
		return response(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", GENERIC_BAD_REQUEST, fields, request);
	}

	/**
	 * Trata requisições malformadas ou com parâmetros inválidos que não chegam a acionar a
	 * validação de bean validation completa, incluindo corpo JSON ilegível, violações de
	 * constraint em parâmetros de método, tipos incompatíveis em parâmetros de requisição e
	 * cabeçalhos obrigatórios ausentes.
	 *
	 * @param exception exceção capturada representando o problema de leitura/validação da requisição
	 * @param request requisição HTTP que originou o erro, usada para extrair o caminho acessado
	 * @return {@link ResponseEntity} com {@link ApiErrorResponse} genérico; resposta HTTP 400
	 *         (Bad Request) com código de erro {@code INVALID_REQUEST}
	 */
	@ExceptionHandler({HttpMessageNotReadableException.class, ConstraintViolationException.class,
			HandlerMethodValidationException.class, MethodArgumentTypeMismatchException.class,
			MissingRequestHeaderException.class})
	ResponseEntity<ApiErrorResponse> malformedRequest(Exception exception, HttpServletRequest request) {
		return response(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", GENERIC_BAD_REQUEST, List.of(), request);
	}

	/**
	 * Trata violações de regras de validação de domínio, lançadas pelas entidades e serviços de
	 * domínio quando um comando ou dado recebido viola invariantes de negócio.
	 *
	 * @param exception exceção de domínio contendo a mensagem descritiva da violação
	 * @param request requisição HTTP que originou o erro, usada para extrair o caminho acessado
	 * @return {@link ResponseEntity} com {@link ApiErrorResponse}; resposta HTTP 400 (Bad Request)
	 *         com código de erro {@code VALIDATION_ERROR}
	 */
	@ExceptionHandler(DomainValidationException.class)
	ResponseEntity<ApiErrorResponse> domainValidation(DomainValidationException exception,
			HttpServletRequest request) {
		return response(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", exception.getMessage(), List.of(), request);
	}

	/**
	 * Trata tentativas de registro de um novo cliente utilizando um e-mail já cadastrado no
	 * sistema.
	 *
	 * @param exception exceção lançada quando o e-mail informado já está associado a uma conta
	 * @param request requisição HTTP que originou o erro, usada para extrair o caminho acessado
	 * @return {@link ResponseEntity} com {@link ApiErrorResponse}; resposta HTTP 409 (Conflict)
	 *         com código de erro {@code EMAIL_ALREADY_REGISTERED}
	 */
	@ExceptionHandler(EmailAlreadyRegisteredException.class)
	ResponseEntity<ApiErrorResponse> duplicatedEmail(EmailAlreadyRegisteredException exception,
			HttpServletRequest request) {
		return response(HttpStatus.CONFLICT, "EMAIL_ALREADY_REGISTERED", exception.getMessage(), List.of(), request);
	}

	/**
	 * Trata falhas de autenticação relacionadas a credenciais inválidas, contas bloqueadas ou
	 * contas inativas, unificando-as em uma resposta genérica para evitar vazamento de informação
	 * sobre qual condição específica ocorreu (proteção contra enumeração de contas).
	 *
	 * @param exception exceção representando a falha de autenticação (credenciais inválidas,
	 *                  conta bloqueada ou conta inativa)
	 * @param request requisição HTTP que originou o erro, usada para extrair o caminho acessado
	 * @return {@link ResponseEntity} com {@link ApiErrorResponse} contendo mensagem genérica;
	 *         resposta HTTP 401 (Unauthorized) com código de erro {@code INVALID_CREDENTIALS}
	 */
	@ExceptionHandler({InvalidCredentialsException.class, UserLockedException.class,
			UserInactiveException.class})
	ResponseEntity<ApiErrorResponse> invalidCredentials(RuntimeException exception, HttpServletRequest request) {
		return response(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid email or password",
				List.of(), request);
	}

	/**
	 * Trata tentativas de acesso a recursos que exigem autenticação, realizadas sem uma sessão
	 * autenticada válida.
	 *
	 * @param exception exceção lançada quando não há usuário autenticado no contexto da requisição
	 * @param request requisição HTTP que originou o erro, usada para extrair o caminho acessado
	 * @return {@link ResponseEntity} com {@link ApiErrorResponse}; resposta HTTP 401 (Unauthorized)
	 *         com código de erro {@code UNAUTHENTICATED}
	 */
	@ExceptionHandler(UnauthenticatedException.class)
	ResponseEntity<ApiErrorResponse> unauthenticated(UnauthenticatedException exception, HttpServletRequest request) {
		return response(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", exception.getMessage(), List.of(), request);
	}

	/**
	 * Trata tentativas de execução de uma operação por um usuário autenticado que não possui a
	 * permissão necessária, de acordo com as regras de autorização da camada de aplicação.
	 *
	 * @param exception exceção lançada quando o {@code Actor} não possui a permissão exigida
	 * @param request requisição HTTP que originou o erro, usada para extrair o caminho acessado
	 * @return {@link ResponseEntity} com {@link ApiErrorResponse} contendo mensagem genérica;
	 *         resposta HTTP 403 (Forbidden) com código de erro {@code ACCESS_DENIED}
	 */
	@ExceptionHandler(ApplicationAccessDeniedException.class)
	ResponseEntity<ApiErrorResponse> accessDenied(ApplicationAccessDeniedException exception,
			HttpServletRequest request) {
		return response(HttpStatus.FORBIDDEN, "ACCESS_DENIED",
				"You do not have permission to perform this operation", List.of(), request);
	}

	/**
	 * Trata tentativas de acesso a um usuário inexistente (por exemplo, ao consultar ou atualizar
	 * um usuário por identificador que não corresponde a nenhum registro).
	 *
	 * @param exception exceção lançada quando o usuário procurado não é encontrado
	 * @param request requisição HTTP que originou o erro, usada para extrair o caminho acessado
	 * @return {@link ResponseEntity} com {@link ApiErrorResponse}; resposta HTTP 404 (Not Found)
	 *         com código de erro {@code USER_NOT_FOUND}
	 */
	@ExceptionHandler(UserNotFoundException.class)
	ResponseEntity<ApiErrorResponse> userNotFound(UserNotFoundException exception, HttpServletRequest request) {
		return response(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", exception.getMessage(), List.of(), request);
	}

	/**
	 * Trata tentativas de consulta ao status de um processo de registro de cliente que não existe
	 * (identificador de registro desconhecido).
	 *
	 * @param exception exceção lançada quando o processo de registro procurado não é encontrado
	 * @param request requisição HTTP que originou o erro, usada para extrair o caminho acessado
	 * @return {@link ResponseEntity} com {@link ApiErrorResponse}; resposta HTTP 404 (Not Found)
	 *         com código de erro {@code REGISTRATION_NOT_FOUND}
	 */
	@ExceptionHandler(CustomerRegistrationNotFoundException.class)
	ResponseEntity<ApiErrorResponse> registrationNotFound(CustomerRegistrationNotFoundException exception,
			HttpServletRequest request) {
		return response(HttpStatus.NOT_FOUND, "REGISTRATION_NOT_FOUND", exception.getMessage(), List.of(), request);
	}

	/**
	 * Trata tentativas de referenciar uma role (papel) inexistente, por exemplo ao atribuir roles
	 * a um usuário informando um código de role que não está cadastrado.
	 *
	 * @param exception exceção lançada quando a role procurada não é encontrada
	 * @param request requisição HTTP que originou o erro, usada para extrair o caminho acessado
	 * @return {@link ResponseEntity} com {@link ApiErrorResponse}; resposta HTTP 404 (Not Found)
	 *         com código de erro {@code ROLE_NOT_FOUND}
	 */
	@ExceptionHandler(RoleNotFoundException.class)
	ResponseEntity<ApiErrorResponse> roleNotFound(RoleNotFoundException exception, HttpServletRequest request) {
		return response(HttpStatus.NOT_FOUND, "ROLE_NOT_FOUND", exception.getMessage(), List.of(), request);
	}

	/**
	 * Trata conflitos de estado ou de regras de negócio que impedem a conclusão da operação
	 * solicitada, agrupando os cenários de: remoção da última role de dono de um recurso, tentativa
	 * de atribuição de uma role inativa, seleção inválida de roles e conflitos de concorrência
	 * otimista (versão desatualizada do recurso).
	 *
	 * @param exception exceção representando o conflito detectado; o código de erro retornado
	 *                  difere conforme o tipo específico da exceção
	 * @param request requisição HTTP que originou o erro, usada para extrair o caminho acessado
	 * @return {@link ResponseEntity} com {@link ApiErrorResponse}; resposta HTTP 409 (Conflict)
	 *         com código de erro {@code LAST_OWNER_REQUIRED} (quando a causa for a remoção do
	 *         último dono) ou {@code IDENTITY_CONFLICT} para os demais casos
	 */
	@ExceptionHandler({LastOwnerException.class, InactiveRoleException.class,
			InvalidRoleSelectionException.class, OptimisticLockingFailureException.class})
	ResponseEntity<ApiErrorResponse> conflict(RuntimeException exception, HttpServletRequest request) {
		String code = exception instanceof LastOwnerException ? "LAST_OWNER_REQUIRED" : "IDENTITY_CONFLICT";
		return response(HttpStatus.CONFLICT, code, exception.getMessage(), List.of(), request);
	}

	/**
	 * Trata qualquer exceção não capturada pelos demais manipuladores, funcionando como uma rede de
	 * segurança (fallback) para evitar o vazamento de detalhes internos da aplicação. Registra a
	 * falha em log com o identificador de correlação para facilitar a investigação posterior.
	 *
	 * @param exception exceção inesperada capturada
	 * @param request requisição HTTP que originou o erro, usada para extrair o caminho acessado
	 * @return {@link ResponseEntity} com {@link ApiErrorResponse} contendo mensagem genérica;
	 *         resposta HTTP 500 (Internal Server Error) com código de erro {@code INTERNAL_ERROR}
	 */
	@ExceptionHandler(Exception.class)
	ResponseEntity<ApiErrorResponse> unexpected(Exception exception, HttpServletRequest request) {
		UUID correlationId = correlationId(request);
		LOGGER.error("Unhandled Identity API failure, correlationId={}", correlationId, exception);
		return response(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "An unexpected error occurred",
				List.of(), request, correlationId);
	}

	/**
	 * Monta a resposta de erro padrão resolvendo automaticamente o identificador de correlação a
	 * partir da requisição.
	 *
	 * @param status status HTTP a ser retornado
	 * @param error código curto identificando o tipo de erro
	 * @param message mensagem descritiva do erro
	 * @param fieldErrors lista de erros de validação por campo, podendo ser vazia
	 * @param request requisição HTTP que originou o erro, usada para extrair o caminho acessado e
	 *                resolver o identificador de correlação
	 * @return {@link ResponseEntity} contendo o {@link ApiErrorResponse} montado e o cabeçalho de
	 *         correlação correspondente
	 */
	private ResponseEntity<ApiErrorResponse> response(HttpStatus status, String error, String message,
			List<FieldErrorResponse> fieldErrors, HttpServletRequest request) {
		return response(status, error, message, fieldErrors, request, correlationId(request));
	}

	/**
	 * Monta a resposta de erro padrão utilizando um identificador de correlação explícito, usado
	 * quando este já foi previamente resolvido (por exemplo, no tratamento de erros inesperados).
	 *
	 * @param status status HTTP a ser retornado
	 * @param error código curto identificando o tipo de erro
	 * @param message mensagem descritiva do erro
	 * @param fieldErrors lista de erros de validação por campo, podendo ser vazia
	 * @param request requisição HTTP que originou o erro, usada para extrair o caminho acessado
	 * @param correlationId identificador de correlação a ser incluído no corpo e no cabeçalho da
	 *                      resposta
	 * @return {@link ResponseEntity} contendo o {@link ApiErrorResponse} montado e o cabeçalho de
	 *         correlação correspondente
	 */
	private ResponseEntity<ApiErrorResponse> response(HttpStatus status, String error, String message,
			List<FieldErrorResponse> fieldErrors, HttpServletRequest request, UUID correlationId) {
		ApiErrorResponse body = new ApiErrorResponse(clock.instant(), status.value(), error, message,
				request.getRequestURI(), correlationId, fieldErrors);
		return ResponseEntity.status(status)
				.header(CorrelationIdResolver.HEADER_NAME, correlationId.toString())
				.body(body);
	}

	/**
	 * Resolve o identificador de correlação a ser usado na resposta de erro, priorizando o valor
	 * já armazenado como atributo da requisição, em seguida o valor recebido no cabeçalho HTTP e,
	 * por fim, gerando um novo identificador aleatório caso nenhum esteja disponível ou seja
	 * inválido.
	 *
	 * @param request requisição HTTP em processamento
	 * @return identificador de correlação resolvido para a requisição atual
	 */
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
