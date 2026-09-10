package com.spacefit.catalog.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Payload do evento {@link ProductActivatedEvent}, carregando apenas os dados necessários
 * para que outros módulos reajam à ativação de um produto, sem expor a entidade JPA.
 *
 * @param productId identificador do produto ativado
 * @param aggregateVersion versão do agregado do produto no momento da ativação
 * @param activatedAt instante em que a ativação foi confirmada
 * @param actorUserId identificador do usuário responsável pela ativação
 */
public record ProductActivatedPayload(UUID productId, long aggregateVersion, Instant activatedAt,
		UUID actorUserId) {
	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public ProductActivatedPayload {
		productId = CatalogEventSupport.required(productId, "Product id is required");
		if (aggregateVersion < 0) throw new IllegalArgumentException("Aggregate version cannot be negative");
		activatedAt = CatalogEventSupport.required(activatedAt, "Product activation timestamp is required");
		actorUserId = CatalogEventSupport.required(actorUserId, "Actor user id is required");
	}
}
