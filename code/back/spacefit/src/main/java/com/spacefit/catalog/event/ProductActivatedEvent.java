package com.spacefit.catalog.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Evento externo publicado quando um produto previamente inativo é ativado (por exemplo,
 * via endpoint administrativo de gestão do catálogo), tornando-o novamente elegível
 * para exibição e venda no Storefront.
 *
 * @param eventId identificador único do evento
 * @param eventType tipo do evento, sempre igual a {@link #EVENT_TYPE}
 * @param occurredAt instante em que a ativação foi confirmada, igual a {@code payload.activatedAt()}
 * @param correlationId identificador de correlação da operação que originou a ativação
 * @param aggregateId identificador do produto ativado, igual a {@code payload.productId()}
 * @param version versão do esquema do evento, sempre igual a {@link #SCHEMA_VERSION}
 * @param payload dados da ativação do produto
 */
public record ProductActivatedEvent(UUID eventId, String eventType, Instant occurredAt,
		UUID correlationId, UUID aggregateId, int version,
		ProductActivatedPayload payload) implements CatalogEvent {
	/** Nome do tipo de evento publicado. */
	public static final String EVENT_TYPE = "ProductActivated";
	/** Versão atual do esquema deste evento. */
	public static final int SCHEMA_VERSION = 1;

	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public ProductActivatedEvent {
		payload = Objects.requireNonNull(payload, "ProductActivated payload is required");
		CatalogEventSupport.validate(eventId, eventType, occurredAt, correlationId, aggregateId,
				version, payload, EVENT_TYPE, payload.productId());
		if (!occurredAt.equals(payload.activatedAt())) {
			throw new IllegalArgumentException("Event timestamp must match activation timestamp");
		}
	}

	/**
	 * Cria um {@link ProductActivatedEvent} preenchendo automaticamente o tipo, a versão
	 * do esquema, o agregado e o instante de ocorrência a partir do payload informado.
	 *
	 * @param eventId identificador único do evento
	 * @param correlationId identificador de correlação da operação que originou a ativação
	 * @param payload dados da ativação do produto
	 * @return evento de ativação de produto pronto para publicação
	 */
	public static ProductActivatedEvent create(UUID eventId, UUID correlationId,
			ProductActivatedPayload payload) {
		return new ProductActivatedEvent(eventId, EVENT_TYPE, payload.activatedAt(), correlationId,
				payload.productId(), SCHEMA_VERSION, payload);
	}
}
