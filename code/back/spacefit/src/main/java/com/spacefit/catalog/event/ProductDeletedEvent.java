package com.spacefit.catalog.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Evento interno publicado quando um produto é excluído do catálogo, permitindo
 * que outros módulos removam referências ao produto que deixou de existir (ex:
 * Storefront removendo vitrines ou favoritos apontando para o produto excluído).
 *
 * @param productId identificador do produto excluído
 * @param actorId identificador do usuário que solicitou a exclusão
 * @param correlationId identificador de correlação da operação que originou o evento
 * @param deletedAt instante em que a exclusão foi confirmada
 */
public record ProductDeletedEvent(UUID productId, UUID actorId, UUID correlationId, Instant deletedAt) {
	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public ProductDeletedEvent {
		Objects.requireNonNull(productId, "Product id is required");
		Objects.requireNonNull(actorId, "Actor id is required");
		Objects.requireNonNull(correlationId, "Correlation id is required");
		Objects.requireNonNull(deletedAt, "Deletion timestamp is required");
	}
}
