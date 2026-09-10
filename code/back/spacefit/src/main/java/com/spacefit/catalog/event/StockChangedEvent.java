package com.spacefit.catalog.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Evento externo publicado sempre que o estoque de uma variante de produto é alterado
 * por uma movimentação confirmada (entrada, saída, reserva, liberação, ajuste, etc.),
 * permitindo que outros módulos acompanhem os níveis de estoque de forma assíncrona.
 *
 * @param eventId identificador único do evento
 * @param eventType tipo do evento, sempre igual a {@link #EVENT_TYPE}
 * @param occurredAt instante em que a mudança de estoque foi confirmada, igual a {@code payload.changedAt()}
 * @param correlationId identificador de correlação da operação que originou a mudança
 * @param aggregateId identificador do registro de estoque afetado
 * @param version versão do esquema do evento, sempre igual a {@link #SCHEMA_VERSION}
 * @param payload dados da movimentação de estoque
 */
public record StockChangedEvent(UUID eventId, String eventType, Instant occurredAt,
		UUID correlationId, UUID aggregateId, int version,
		StockChangedPayload payload) implements CatalogEvent {
	/** Nome do tipo de evento publicado. */
	public static final String EVENT_TYPE = "StockChanged";
	/** Versão atual do esquema deste evento. */
	public static final int SCHEMA_VERSION = 1;

	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public StockChangedEvent {
		payload = Objects.requireNonNull(payload, "StockChanged payload is required");
		CatalogEventSupport.validate(eventId, eventType, occurredAt, correlationId, aggregateId,
				version, payload, EVENT_TYPE, aggregateId);
		if (!occurredAt.equals(payload.changedAt())) {
			throw new IllegalArgumentException("Event timestamp must match stock change timestamp");
		}
	}

	/**
	 * Cria um {@link StockChangedEvent} preenchendo automaticamente o tipo, a versão
	 * do esquema e o instante de ocorrência a partir do payload informado.
	 *
	 * @param eventId identificador único do evento
	 * @param correlationId identificador de correlação da operação que originou a mudança
	 * @param stockId identificador do registro de estoque afetado
	 * @param payload dados da movimentação de estoque
	 * @return evento de mudança de estoque pronto para publicação
	 */
	public static StockChangedEvent create(UUID eventId, UUID correlationId,
			UUID stockId, StockChangedPayload payload) {
		return new StockChangedEvent(eventId, EVENT_TYPE, payload.changedAt(), correlationId,
				stockId, SCHEMA_VERSION, payload);
	}
}
