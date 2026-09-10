package com.spacefit.catalog.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Evento externo publicado quando uma reserva de estoque é liberada (por exemplo, após
 * o cancelamento de um pedido ou a expiração de uma reserva temporária), devolvendo a
 * quantidade reservada à disponibilidade de venda.
 *
 * @param eventId identificador único do evento
 * @param eventType tipo do evento, sempre igual a {@link #EVENT_TYPE}
 * @param occurredAt instante em que a liberação foi confirmada, igual a {@code payload.releasedAt()}
 * @param correlationId identificador de correlação da operação que originou a liberação
 * @param aggregateId identificador da reserva liberada, igual a {@code payload.reservationId()}
 * @param version versão do esquema do evento, sempre igual a {@link #SCHEMA_VERSION}
 * @param payload dados da liberação da reserva de estoque
 */
public record StockReleasedEvent(UUID eventId, String eventType, Instant occurredAt,
		UUID correlationId, UUID aggregateId, int version,
		StockReleasedPayload payload) implements CatalogEvent {
	/** Nome do tipo de evento publicado. */
	public static final String EVENT_TYPE = "StockReleased";
	/** Versão atual do esquema deste evento. */
	public static final int SCHEMA_VERSION = 1;

	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public StockReleasedEvent {
		payload = Objects.requireNonNull(payload, "StockReleased payload is required");
		CatalogEventSupport.validate(eventId, eventType, occurredAt, correlationId, aggregateId,
				version, payload, EVENT_TYPE, payload.reservationId());
		if (!occurredAt.equals(payload.releasedAt())) {
			throw new IllegalArgumentException("Event timestamp must match release timestamp");
		}
	}

	/**
	 * Cria um {@link StockReleasedEvent} preenchendo automaticamente o tipo, a versão
	 * do esquema, o agregado e o instante de ocorrência a partir do payload informado.
	 *
	 * @param eventId identificador único do evento
	 * @param correlationId identificador de correlação da operação que originou a liberação
	 * @param payload dados da liberação da reserva de estoque
	 * @return evento de liberação de estoque pronto para publicação
	 */
	public static StockReleasedEvent create(UUID eventId, UUID correlationId,
			StockReleasedPayload payload) {
		return new StockReleasedEvent(eventId, EVENT_TYPE, payload.releasedAt(), correlationId,
				payload.reservationId(), SCHEMA_VERSION, payload);
	}
}
