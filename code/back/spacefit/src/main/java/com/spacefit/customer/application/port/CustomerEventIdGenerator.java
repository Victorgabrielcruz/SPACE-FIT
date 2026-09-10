package com.spacefit.customer.application.port;

import java.util.UUID;

/**
 * Port hexagonal responsável por gerar identificadores únicos para eventos
 * publicados pelo módulo Customer (por exemplo, {@code CustomerCreatedEvent}).
 * A implementação concreta reside em infrastructure.
 */
@FunctionalInterface
public interface CustomerEventIdGenerator {

	/**
	 * Gera um novo identificador único de evento.
	 *
	 * @return o identificador gerado
	 */
	UUID generate();
}
