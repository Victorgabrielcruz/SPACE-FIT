package com.spacefit.catalog.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Payload do evento {@link ProductDeactivatedEvent}, carregando os dados necessários para
 * que outros módulos reajam à desativação de um produto, sem expor a entidade JPA.
 *
 * @param productId identificador do produto desativado
 * @param aggregateVersion versão do agregado do produto no momento da desativação
 * @param deactivatedAt instante em que a desativação foi confirmada
 * @param actorUserId identificador do usuário responsável pela desativação
 * @param reason motivo da desativação, opcional; quando informado, não pode ser em branco
 */
public record ProductDeactivatedPayload(UUID productId, long aggregateVersion, Instant deactivatedAt,
		UUID actorUserId, String reason) {
	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public ProductDeactivatedPayload {
		productId = CatalogEventSupport.required(productId, "Product id is required");
		if (aggregateVersion < 0) throw new IllegalArgumentException("Aggregate version cannot be negative");
		deactivatedAt = CatalogEventSupport.required(deactivatedAt, "Product deactivation timestamp is required");
		actorUserId = CatalogEventSupport.required(actorUserId, "Actor user id is required");
		if (reason != null && reason.isBlank()) throw new IllegalArgumentException("Reason cannot be blank");
	}
}
