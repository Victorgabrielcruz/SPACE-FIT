package com.spacefit.catalog.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Contrato comum a todo evento de domínio versionado publicado pelo módulo {@code catalog}.
 *
 * <p>Define os metadados obrigatórios que acompanham qualquer evento externo (identificador
 * do evento, tipo, momento de ocorrência, correlação, agregado de origem, versão do esquema
 * e o {@code payload} específico do evento), permitindo que consumidores de outros módulos
 * (por exemplo notification, reporting) interpretem e roteiem o evento de forma uniforme.
 */
public interface CatalogEvent {

	/**
	 * Identificador único do evento, usado para idempotência e rastreabilidade.
	 *
	 * @return identificador do evento
	 */
	UUID eventId();

	/**
	 * Nome do tipo de evento (ex: {@code "ProductCreated"}), usado para roteamento e desserialização.
	 *
	 * @return tipo do evento
	 */
	String eventType();

	/**
	 * Momento em que o fato de domínio representado pelo evento efetivamente ocorreu.
	 *
	 * @return instante de ocorrência do evento
	 */
	Instant occurredAt();

	/**
	 * Identificador de correlação que permite rastrear a mesma operação de negócio
	 * através de múltiplos eventos e módulos.
	 *
	 * @return identificador de correlação
	 */
	UUID correlationId();

	/**
	 * Identificador do agregado de domínio ao qual este evento se refere.
	 *
	 * @return identificador do agregado de origem
	 */
	UUID aggregateId();

	/**
	 * Versão do esquema do evento, usada para evolução compatível do contrato publicado.
	 *
	 * @return versão do esquema do evento
	 */
	int version();

	/**
	 * Dados específicos do evento, sem expor entidades JPA nem informações sensíveis.
	 *
	 * @return payload do evento
	 */
	Object payload();
}
