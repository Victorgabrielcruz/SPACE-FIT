package com.spacefit.customer.api.common;

import com.spacefit.shared.CorrelationContext;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Componente utilitário que expõe o identificador de correlação da requisição
 * atual e o nome do header HTTP {@code X-Correlation-Id} usado para
 * propagá-lo em mutações e respostas de erro do módulo Customer.
 */
@Component
public final class CustomerCorrelationId {

	/** Nome do header HTTP usado para transportar o identificador de correlação. */
	public static final String HEADER_NAME = "X-Correlation-Id";

	private final CorrelationContext context;

	/**
	 * Constrói o componente com o contexto compartilhado de correlação.
	 *
	 * @param context contexto de correlação da requisição atual
	 */
	public CustomerCorrelationId(CorrelationContext context) {
		this.context = context;
	}

	/**
	 * Obtém o identificador de correlação da requisição atual.
	 *
	 * @return o identificador de correlação corrente
	 */
	public UUID current() {
		return context.correlationId();
	}
}
