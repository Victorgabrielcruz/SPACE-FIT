package com.spacefit.catalog.application.port;

import java.util.UUID;

/**
 * Port de saída (outbound) responsável por gerar identificadores únicos para eventos de
 * domínio publicados pelo módulo de catálogo, permitindo que a estratégia de geração
 * (ex.: UUID aleatório, sequencial, etc.) seja definida pela camada de infraestrutura.
 */
@FunctionalInterface
public interface CatalogEventIdGenerator {
	/**
	 * Gera um novo identificador único para um evento de domínio.
	 *
	 * @return identificador único gerado para o evento
	 */
	UUID generate();
}
