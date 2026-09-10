package com.spacefit.catalog.application.port;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Port de saída (outbound) que abstrai a propagação de um identificador de correlação
 * (correlation id) fornecido por um chamador externo através de uma invocação síncrona ao
 * módulo de catálogo, permitindo rastrear (tracing) uma requisição que atravessa múltiplos módulos.
 *
 * <p>Propagates a caller-owned correlation id across a synchronous module invocation.</p>
 */
public interface CatalogCorrelationScope {

	/**
	 * Executa a operação informada associando o {@code correlationId} ao contexto corrente,
	 * de forma que ele fique disponível durante toda a execução síncrona da operação.
	 *
	 * @param <T> tipo do resultado retornado pela operação
	 * @param correlationId identificador de correlação a ser propagado durante a execução
	 * @param operation operação a ser executada dentro do escopo do correlation id
	 * @return o resultado produzido pela operação
	 */
	<T> T withCorrelation(UUID correlationId, Supplier<T> operation);

	/**
	 * Obtém o identificador de correlação atualmente associado ao escopo de execução, se houver.
	 *
	 * @return o correlation id corrente, ou {@link Optional#empty()} caso nenhum esteja definido
	 */
	Optional<UUID> currentCorrelationId();
}
