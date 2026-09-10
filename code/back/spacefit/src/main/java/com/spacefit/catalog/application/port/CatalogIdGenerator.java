package com.spacefit.catalog.application.port;

import java.util.UUID;

/**
 * Port de saída (outbound) responsável por gerar identificadores únicos para as entidades do
 * módulo de catálogo (produtos, categorias, variantes, etc.), permitindo que a estratégia de
 * geração seja definida pela camada de infraestrutura.
 */
public interface CatalogIdGenerator {

	/**
	 * Gera um novo identificador único para uma entidade do catálogo.
	 *
	 * @return identificador único gerado
	 */
	UUID generate();
}
