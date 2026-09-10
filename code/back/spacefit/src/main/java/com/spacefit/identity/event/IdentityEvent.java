package com.spacefit.identity.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Metadata required for every event owned by Identity.
 *
 * <p>Concrete events are intentionally added only together with a real consumer.
 * Their payload must be minimal and must never expose credentials or session data.</p>
 *
 * <p>Todo evento de domínio publicado pelo módulo Identity deve implementar esta interface,
 * garantindo um conjunto mínimo de metadados de rastreabilidade (identificador do evento,
 * tipo, momento de ocorrência, correlação entre eventos relacionados e versão do agregado).</p>
 */
public interface IdentityEvent {

	/**
	 * Identificador único deste evento.
	 *
	 * @return o {@link UUID} que identifica de forma única esta instância de evento
	 */
	UUID eventId();

	/**
	 * Tipo/nome lógico do evento, usado para roteamento e desserialização por consumidores.
	 *
	 * @return o nome do tipo do evento (por exemplo, {@code "UserRegistered"})
	 */
	String eventType();

	/**
	 * Momento em que o evento efetivamente ocorreu no domínio.
	 *
	 * @return o {@link Instant} de ocorrência do evento
	 */
	Instant occurredAt();

	/**
	 * Identificador de correlação usado para rastrear uma cadeia de eventos/ações relacionadas
	 * (por exemplo, todos os eventos originados de uma mesma requisição).
	 *
	 * @return o {@link UUID} de correlação
	 */
	UUID correlationId();

	/**
	 * Identificador do agregado de domínio que originou o evento (por exemplo, o id do usuário).
	 *
	 * @return o {@link UUID} do agregado raiz relacionado ao evento
	 */
	UUID aggregateId();

	/**
	 * Versão do agregado no momento em que o evento foi gerado, usada para controle de
	 * ordenação e concorrência otimista.
	 *
	 * @return a versão numérica do agregado
	 */
	int version();
}
