package com.spacefit.catalog.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Evento interno publicado quando uma categoria é excluída do catálogo, permitindo
 * que outros módulos removam referências a ela (ex: Storefront removendo produtos
 * vinculados a uma categoria inexistente).
 *
 * @param categoryId identificador da categoria excluída
 * @param actorId identificador do usuário que solicitou a exclusão
 * @param correlationId identificador de correlação da operação que originou o evento
 * @param deletedAt instante em que a exclusão foi confirmada
 */
public record CategoryDeletedEvent(UUID categoryId, UUID actorId, UUID correlationId, Instant deletedAt) {
	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public CategoryDeletedEvent {
		Objects.requireNonNull(categoryId, "Category id is required");
		Objects.requireNonNull(actorId, "Actor id is required");
		Objects.requireNonNull(correlationId, "Correlation id is required");
		Objects.requireNonNull(deletedAt, "Deletion timestamp is required");
	}
}
