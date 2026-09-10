package com.spacefit.catalog.event;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Payload do evento {@link StockReleasedEvent}, carregando os dados da reserva liberada
 * e os itens de estoque devolvidos à disponibilidade, sem expor entidades JPA.
 *
 * @param reservationId identificador da reserva de estoque liberada
 * @param referenceType tipo da referência externa associada à reserva (ex: pedido)
 * @param referenceId identificador da referência externa associada à reserva
 * @param items lista de itens (variante e quantidade) liberados pela reserva, não pode ser vazia
 * @param releasedAt instante em que a liberação foi confirmada
 * @param reasonCode código do motivo da liberação, não pode ser em branco
 */
public record StockReleasedPayload(UUID reservationId, String referenceType, UUID referenceId,
		List<StockReservationItemPayload> items, Instant releasedAt, String reasonCode) {
	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public StockReleasedPayload {
		reservationId = CatalogEventSupport.required(reservationId, "Reservation id is required");
		referenceType = Objects.requireNonNull(referenceType, "Reference type is required");
		referenceId = CatalogEventSupport.required(referenceId, "Reference id is required");
		items = List.copyOf(Objects.requireNonNull(items, "Reservation items are required"));
		if (items.isEmpty()) throw new IllegalArgumentException("Reservation items cannot be empty");
		releasedAt = CatalogEventSupport.required(releasedAt, "Release timestamp is required");
		reasonCode = Objects.requireNonNull(reasonCode, "Release reason code is required").strip();
		if (reasonCode.isEmpty()) throw new IllegalArgumentException("Release reason code cannot be blank");
	}
}
