package com.spacefit.catalog.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Evento externo publicado quando um produto ativo é desativado (por exemplo, via
 * endpoint administrativo de gestão do catálogo), tornando-o indisponível para
 * exibição e venda no Storefront.
 *
 * @param eventId identificador único do evento
 * @param eventType tipo do evento, sempre igual a {@link #EVENT_TYPE}
 * @param occurredAt instante em que a desativação foi confirmada, igual a {@code payload.deactivatedAt()}
 * @param correlationId identificador de correlação da operação que originou a desativação
 * @param aggregateId identificador do produto desativado, igual a {@code payload.productId()}
 * @param version versão do esquema do evento, sempre igual a {@link #SCHEMA_VERSION}
 * @param payload dados da desativação do produto
 */
public record ProductDeactivatedEvent(UUID eventId, String eventType, Instant occurredAt,
		UUID correlationId, UUID aggregateId, int version,
		ProductDeactivatedPayload payload) implements CatalogEvent {
	/** Nome do tipo de evento publicado. */
	public static final String EVENT_TYPE = "ProductDeactivated";
	/** Versão atual do esquema deste evento. */
	public static final int SCHEMA_VERSION = 1;

	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public ProductDeactivatedEvent {
		payload = Objects.requireNonNull(payload, "ProductDeactivated payload is required");
		CatalogEventSupport.validate(eventId, eventType, occurredAt, correlationId, aggregateId,
				version, payload, EVENT_TYPE, payload.productId());
		if (!occurredAt.equals(payload.deactivatedAt())) {
			throw new IllegalArgumentException("Event timestamp must match deactivation timestamp");
		}
	}

	/**
	 * Cria um {@link ProductDeactivatedEvent} preenchendo automaticamente o tipo, a versão
	 * do esquema, o agregado e o instante de ocorrência a partir do payload informado.
	 *
	 * @param eventId identificador único do evento
	 * @param correlationId identificador de correlação da operação que originou a desativação
	 * @param payload dados da desativação do produto
	 * @return evento de desativação de produto pronto para publicação
	 */
	public static ProductDeactivatedEvent create(UUID eventId, UUID correlationId,
			ProductDeactivatedPayload payload) {
		return new ProductDeactivatedEvent(eventId, EVENT_TYPE, payload.deactivatedAt(), correlationId,
				payload.productId(), SCHEMA_VERSION, payload);
	}
}
