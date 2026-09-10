package com.spacefit.identity.infrastructure.security;

import com.spacefit.identity.api.common.CorrelationIdResolver;
import com.spacefit.identity.application.port.UuidGenerator;
import com.spacefit.shared.CorrelationContext;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.UUID;

/**
 * Adaptador de infraestrutura que implementa a porta técnica {@link CorrelationContext} usando o
 * ciclo de vida de uma requisição HTTP do Spring Web.
 *
 * <p>Resolve o identificador de correlação (correlation id) de uma requisição a partir do
 * cabeçalho HTTP definido em {@link CorrelationIdResolver#HEADER_NAME}. Caso o cabeçalho esteja
 * ausente ou contenha um valor que não seja um UUID válido, um novo identificador é gerado via
 * {@link UuidGenerator}, nunca refletindo de volta ao cliente um valor externo malformado. O
 * identificador resolvido é armazenado como atributo da requisição para reaproveitamento durante
 * todo o processamento, garantindo que múltiplas chamadas dentro da mesma requisição HTTP
 * retornem sempre o mesmo correlation id (usado, por exemplo, em registros de
 * {@link com.spacefit.identity.domain.audit.AuditLog}).</p>
 */
@Component
final class HttpCorrelationContext implements CorrelationContext {

	private final UuidGenerator uuidGenerator;

	/**
	 * Cria o contexto de correlação HTTP.
	 *
	 * @param uuidGenerator gerador de identificadores únicos usado quando não há um correlation
	 *        id válido disponível na requisição
	 */
	HttpCorrelationContext(UuidGenerator uuidGenerator) {
		this.uuidGenerator = uuidGenerator;
	}

	/**
	 * Resolve o identificador de correlação da requisição HTTP atual, obtida a partir do
	 * {@link RequestContextHolder}.
	 *
	 * @return o identificador de correlação da requisição em andamento
	 * @throws IllegalStateException se não houver uma requisição HTTP associada à thread atual
	 */
	@Override
	public UUID correlationId() {
		ServletRequestAttributes attributes = RequestContextHolder.getRequestAttributes()
				instanceof ServletRequestAttributes servlet ? servlet : null;
		if (attributes == null) {
			throw new IllegalStateException("An HTTP request is required to resolve the correlation id");
		}
		return correlationId(attributes.getRequest());
	}

	/**
	 * Resolve o identificador de correlação de uma requisição HTTP específica, reaproveitando um
	 * valor já resolvido anteriormente (armazenado como atributo da requisição) quando disponível.
	 *
	 * @param request requisição HTTP da qual o correlation id deve ser resolvido
	 * @return o identificador de correlação resolvido ou gerado para a requisição
	 */
	UUID correlationId(HttpServletRequest request) {
		Object existing = request.getAttribute(REQUEST_ATTRIBUTE);
		if (existing instanceof UUID correlationId) {
			return correlationId;
		}
		UUID correlationId = parse(request.getHeader(CorrelationIdResolver.HEADER_NAME));
		request.setAttribute(REQUEST_ATTRIBUTE, correlationId);
		return correlationId;
	}

	/**
	 * Converte o valor do cabeçalho de correlação em um {@link UUID}, gerando um novo
	 * identificador caso o valor seja ausente ou não represente um UUID válido.
	 *
	 * @param header valor bruto do cabeçalho de correlação, ou {@code null} se ausente
	 * @return o UUID resultante da conversão do cabeçalho, ou um novo UUID gerado
	 */
	private UUID parse(String header) {
		if (header != null) {
			try {
				return UUID.fromString(header.trim());
			} catch (IllegalArgumentException ignored) {
				// Invalid external identifiers are replaced and never reflected.
			}
		}
		return uuidGenerator.generate();
	}
}
