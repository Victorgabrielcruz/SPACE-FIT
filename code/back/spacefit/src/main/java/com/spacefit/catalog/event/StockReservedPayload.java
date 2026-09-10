package com.spacefit.catalog.event;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Payload do evento {@link StockReservedEvent}, carregando os dados da reserva criada
 * e os itens de estoque reservados, sem expor entidades JPA.
 *
 * @param reservationId identificador da reserva de estoque criada
 * @param referenceType tipo da referência externa associada à reserva (ex: pedido)
 * @param referenceId identificador da referência externa associada à reserva
 * @param items lista de itens (variante e quantidade) reservados, não pode ser vazia
 * @param reservedAt instante em que a reserva foi confirmada
 */
public record StockReservedPayload(UUID reservationId, String referenceType, UUID referenceId,
		List<StockReservationItemPayload> items, Instant reservedAt) {
	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public StockReservedPayload {
		reservationId = CatalogEventSupport.required(reservationId, "Reservation id is required");
		referenceType = Objects.requireNonNull(referenceType, "Reference type is required");
		referenceId = CatalogEventSupport.required(referenceId, "Reference id is required");
		items = List.copyOf(Objects.requireNonNull(items, "Reservation items are required"));
		if (items.isEmpty()) throw new IllegalArgumentException("Reservation items cannot be empty");
		reservedAt = CatalogEventSupport.required(reservedAt, "Reservation timestamp is required");
	}
}
