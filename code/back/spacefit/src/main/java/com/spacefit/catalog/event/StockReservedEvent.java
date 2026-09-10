package com.spacefit.catalog.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Evento externo publicado quando uma reserva de estoque é criada (por exemplo, ao
 * confirmar um pedido), retirando temporariamente a quantidade reservada da
 * disponibilidade de venda até que seja liberada ou consumida.
 *
 * @param eventId identificador único do evento
 * @param eventType tipo do evento, sempre igual a {@link #EVENT_TYPE}
 * @param occurredAt instante em que a reserva foi confirmada, igual a {@code payload.reservedAt()}
 * @param correlationId identificador de correlação da operação que originou a reserva
 * @param aggregateId identificador da reserva criada, igual a {@code payload.reservationId()}
 * @param version versão do esquema do evento, sempre igual a {@link #SCHEMA_VERSION}
 * @param payload dados da reserva de estoque
 */
public record StockReservedEvent(UUID eventId, String eventType, Instant occurredAt,
		UUID correlationId, UUID aggregateId, int version,
		StockReservedPayload payload) implements CatalogEvent {
	/** Nome do tipo de evento publicado. */
	public static final String EVENT_TYPE = "StockReserved";
	/** Versão atual do esquema deste evento. */
	public static final int SCHEMA_VERSION = 1;

	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public StockReservedEvent {
		payload = Objects.requireNonNull(payload, "StockReserved payload is required");
		CatalogEventSupport.validate(eventId, eventType, occurredAt, correlationId, aggregateId,
				version, payload, EVENT_TYPE, payload.reservationId());
		if (!occurredAt.equals(payload.reservedAt())) {
			throw new IllegalArgumentException("Event timestamp must match reservation timestamp");
		}
	}

	/**
	 * Cria um {@link StockReservedEvent} preenchendo automaticamente o tipo, a versão
	 * do esquema, o agregado e o instante de ocorrência a partir do payload informado.
	 *
	 * @param eventId identificador único do evento
	 * @param correlationId identificador de correlação da operação que originou a reserva
	 * @param payload dados da reserva de estoque
	 * @return evento de reserva de estoque pronto para publicação
	 */
	public static StockReservedEvent create(UUID eventId, UUID correlationId,
			StockReservedPayload payload) {
		return new StockReservedEvent(eventId, EVENT_TYPE, payload.reservedAt(), correlationId,
				payload.reservationId(), SCHEMA_VERSION, payload);
	}
}
