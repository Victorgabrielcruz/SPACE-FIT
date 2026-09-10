package com.spacefit.customer.application.port;

import java.util.UUID;

/**
 * Port hexagonal responsável por gerar identificadores únicos para novos
 * agregados {@code Customer}. A implementação concreta reside em
 * infrastructure.
 */
@FunctionalInterface
public interface CustomerIdGenerator {

	/**
	 * Gera um novo identificador único de Customer.
	 *
	 * @return o identificador gerado
	 */
	UUID generate();
}
