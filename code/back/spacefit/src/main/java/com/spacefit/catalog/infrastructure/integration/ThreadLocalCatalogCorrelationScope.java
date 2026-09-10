package com.spacefit.catalog.infrastructure.integration;

import com.spacefit.catalog.application.port.CatalogCorrelationScope;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Implementação de {@link CatalogCorrelationScope} baseada em {@link ThreadLocal},
 * usada para propagar o identificador de correlação (tracing) entre chamadas
 * realizadas na mesma thread dentro do módulo {@code catalog}.
 *
 * <p>Permite que operações internas (ex: processamento assíncrono, listeners de
 * eventos) associem um identificador de correlação a uma operação em andamento,
 * de forma que os eventos publicados durante essa operação herdem o mesmo
 * {@code correlationId}, mesmo sem um contexto de requisição HTTP ativo.</p>
 */
@Component
public final class ThreadLocalCatalogCorrelationScope implements CatalogCorrelationScope {

	private final ThreadLocal<UUID> current = new ThreadLocal<>();

	/**
	 * Executa a operação informada com o identificador de correlação vinculado à
	 * thread atual, restaurando o valor anterior (ou removendo-o) ao término,
	 * mesmo em caso de exceção.
	 *
	 * @param correlationId identificador de correlação a propagar durante a operação
	 * @param operation operação a ser executada sob o escopo de correlação
	 * @param <T> tipo do resultado produzido pela operação
	 * @return resultado produzido pela operação
	 * @throws NullPointerException se {@code correlationId} ou {@code operation} forem {@code null}
	 */
	@Override
	public <T> T withCorrelation(UUID correlationId, Supplier<T> operation) {
		Objects.requireNonNull(correlationId, "Correlation id is required");
		Objects.requireNonNull(operation, "Correlated operation is required");
		UUID previous = current.get();
		current.set(correlationId);
		try {
			return operation.get();
		} finally {
			if (previous == null) {
				current.remove();
			} else {
				current.set(previous);
			}
		}
	}

	/**
	 * Obtém o identificador de correlação atualmente vinculado à thread corrente,
	 * quando houver uma operação em andamento sob {@link #withCorrelation}.
	 *
	 * @return identificador de correlação atual, ou vazio se nenhum estiver vinculado
	 */
	@Override
	public Optional<UUID> currentCorrelationId() {
		return Optional.ofNullable(current.get());
	}
}
