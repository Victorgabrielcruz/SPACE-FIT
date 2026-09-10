package com.spacefit.identity.api.common;

import com.spacefit.shared.CorrelationContext;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Componente responsável por resolver o identificador de correlação (correlation ID) associado a
 * uma requisição, delegando ao {@link CorrelationContext} compartilhado do módulo {@code shared}.
 *
 * <p>O identificador de correlação é utilizado para rastrear uma requisição através de múltiplos
 * componentes e logs, sendo enviado/recebido via o cabeçalho HTTP {@value #HEADER_NAME}.</p>
 */
@Component
public final class CorrelationIdResolver {

	/** Nome do cabeçalho HTTP utilizado para transportar o identificador de correlação. */
	public static final String HEADER_NAME = "X-Correlation-ID";

	private final CorrelationContext correlations;

	/**
	 * Cria o resolvedor injetando o contexto de correlação compartilhado da aplicação.
	 *
	 * @param correlations contexto de correlação responsável por fornecer o identificador
	 *                      corrente da requisição em processamento
	 */
	public CorrelationIdResolver(CorrelationContext correlations) {
		this.correlations = correlations;
	}

	/**
	 * Resolve o identificador de correlação a ser utilizado na resposta atual.
	 *
	 * @param value valor do cabeçalho de correlação recebido na requisição (atualmente não
	 *              utilizado diretamente por esta implementação, que delega ao
	 *              {@link CorrelationContext})
	 * @return identificador de correlação corrente, fornecido pelo {@link CorrelationContext}
	 */
	public UUID resolve(String value) {
		return correlations.correlationId();
	}
}
