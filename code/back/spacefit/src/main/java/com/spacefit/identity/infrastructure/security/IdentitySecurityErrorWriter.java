package com.spacefit.identity.infrastructure.security;

import com.spacefit.identity.api.common.CorrelationIdResolver;
import com.spacefit.identity.application.port.UuidGenerator;
import com.spacefit.shared.CorrelationContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Componente utilitário responsável por escrever respostas de erro de segurança em formato JSON
 * padronizado, reutilizado por {@link IdentityAuthenticationEntryPoint} (HTTP 401) e
 * {@link IdentityAccessDeniedHandler} (HTTP 403).
 *
 * <p>Garante que toda resposta de erro de segurança inclua o identificador de correlação da
 * requisição (para rastreabilidade e correlação com registros de auditoria/logs), timestamp,
 * status HTTP, código de erro estável, mensagem genérica e o cabeçalho {@code Cache-Control:
 * no-store}, evitando que respostas de erro sensíveis sejam armazenadas em cache por
 * intermediários HTTP.</p>
 */
@Component
final class IdentitySecurityErrorWriter {

	private final ObjectMapper objectMapper;
	private final Clock clock;
	private final UuidGenerator uuidGenerator;

	/**
	 * Cria o escritor de erros de segurança.
	 *
	 * @param objectMapper serializador JSON usado para escrever o corpo da resposta
	 * @param clock relógio usado para carimbar o timestamp do erro
	 * @param uuidGenerator gerador de identificadores únicos usado quando não há um correlation
	 *        id válido disponível na requisição
	 */
	IdentitySecurityErrorWriter(ObjectMapper objectMapper, Clock clock, UuidGenerator uuidGenerator) {
		this.objectMapper = objectMapper;
		this.clock = clock;
		this.uuidGenerator = uuidGenerator;
	}

	/**
	 * Escreve uma resposta de erro de segurança em formato JSON padronizado na resposta HTTP
	 * informada.
	 *
	 * @param request requisição HTTP associada ao erro, usada para extrair o correlation id e o
	 *        caminho da requisição
	 * @param response resposta HTTP onde o corpo do erro será escrito
	 * @param status código de status HTTP a ser definido na resposta
	 * @param error código de erro estável (por exemplo, {@code "UNAUTHENTICATED"} ou
	 *        {@code "ACCESS_DENIED"})
	 * @param message mensagem genérica descrevendo o erro, sem detalhes sensíveis
	 * @throws IOException se ocorrer um erro de E/S ao escrever o corpo da resposta
	 */
	void write(HttpServletRequest request, HttpServletResponse response, int status,
			String error, String message) throws IOException {
		UUID correlationId = correlationId(request);
		response.setStatus(status);
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setCharacterEncoding("UTF-8");
		response.setHeader(CorrelationIdResolver.HEADER_NAME, correlationId.toString());
		response.setHeader("Cache-Control", "no-store");
		objectMapper.writeValue(response.getOutputStream(), Map.of(
				"timestamp", clock.instant().toString(),
				"status", status,
				"error", error,
				"message", message,
				"path", request.getRequestURI(),
				"correlationId", correlationId,
				"fieldErrors", List.of()));
	}

	/**
	 * Resolve o identificador de correlação associado à requisição informada, reaproveitando o
	 * valor já resolvido pelo {@link CorrelationIdFilter} (armazenado como atributo da
	 * requisição) quando disponível, ou extraindo do cabeçalho HTTP correspondente, com fallback
	 * para geração de um novo identificador caso ausente ou inválido.
	 *
	 * @param request requisição HTTP da qual o correlation id deve ser resolvido
	 * @return o identificador de correlação resolvido ou gerado para a requisição
	 */
	private UUID correlationId(HttpServletRequest request) {
		Object resolved = request.getAttribute(CorrelationContext.REQUEST_ATTRIBUTE);
		if (resolved instanceof UUID correlationId) {
			return correlationId;
		}
		String header = request.getHeader(CorrelationIdResolver.HEADER_NAME);
		if (header != null) {
			try {
				return UUID.fromString(header.trim());
			} catch (IllegalArgumentException ignored) {
				// Never reflect an invalid external identifier.
			}
		}
		return uuidGenerator.generate();
	}
}
