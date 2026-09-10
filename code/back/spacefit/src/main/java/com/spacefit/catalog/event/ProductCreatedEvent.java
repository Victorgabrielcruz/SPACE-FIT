package com.spacefit.catalog.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Evento externo publicado quando um novo produto é criado e persistido no catálogo,
 * permitindo que outros módulos (ex: notification, reporting) sejam notificados
 * assincronamente sobre a inclusão do produto.
 *
 * @param eventId identificador único do evento
 * @param eventType tipo do evento, sempre igual a {@link #EVENT_TYPE}
 * @param occurredAt instante em que a criação foi confirmada, igual a {@code payload.createdAt()}
 * @param correlationId identificador de correlação da operação que originou a criação
 * @param aggregateId identificador do produto criado, igual a {@code payload.productId()}
 * @param version versão do esquema do evento, sempre igual a {@link #SCHEMA_VERSION}
 * @param payload dados da criação do produto
 */
public record ProductCreatedEvent(UUID eventId, String eventType, Instant occurredAt,
		UUID correlationId, UUID aggregateId, int version,
		ProductCreatedPayload payload) implements CatalogEvent {
	/** Nome do tipo de evento publicado. */
	public static final String EVENT_TYPE = "ProductCreated";
	/** Versão atual do esquema deste evento. */
	public static final int SCHEMA_VERSION = 1;

	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public ProductCreatedEvent {
		payload = Objects.requireNonNull(payload, "ProductCreated payload is required");
		CatalogEventSupport.validate(eventId, eventType, occurredAt, correlationId, aggregateId,
				version, payload, EVENT_TYPE, payload.productId());
		if (!occurredAt.equals(payload.createdAt())) {
			throw new IllegalArgumentException("Event timestamp must match product creation timestamp");
		}
	}

	/**
	 * Cria um {@link ProductCreatedEvent} preenchendo automaticamente o tipo, a versão
	 * do esquema, o agregado e o instante de ocorrência a partir do payload informado.
	 *
	 * @param eventId identificador único do evento
	 * @param correlationId identificador de correlação da operação que originou a criação
	 * @param payload dados da criação do produto
	 * @return evento de criação de produto pronto para publicação
	 */
	public static ProductCreatedEvent create(UUID eventId, UUID correlationId,
			ProductCreatedPayload payload) {
		return new ProductCreatedEvent(eventId, EVENT_TYPE, payload.createdAt(), correlationId,
				payload.productId(), SCHEMA_VERSION, payload);
	}
}
