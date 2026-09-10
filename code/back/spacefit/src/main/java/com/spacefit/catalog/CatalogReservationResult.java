package com.spacefit.catalog;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Resultado idempotente de uma operação de reserva de estoque, sem expor o agregado de domínio
 * subjacente. Representa o estado atual de uma reserva (criada, consumida ou liberada) para o
 * módulo consumidor da operação.
 *
 * @param reservationId identificador único da reserva de estoque
 * @param referenceType tipo da entidade de negócio que originou a reserva (ex: "ORDER")
 * @param referenceId identificador da entidade de negócio que originou a reserva
 * @param status estado atual da reserva (ex: reservado, consumido, liberado)
 * @param createdAt instante em que a reserva foi criada
 * @param consumedAt instante em que a reserva foi consumida, ou {@code null} se ainda não consumida
 * @param releasedAt instante em que a reserva foi liberada, ou {@code null} se ainda não liberada
 * @param items itens (variante e quantidade) associados à reserva
 */
public record CatalogReservationResult(UUID reservationId, String referenceType, UUID referenceId,
		String status, Instant createdAt, Instant consumedAt, Instant releasedAt,
		List<CatalogItemRequest> items) {

	/**
	 * Garante que a lista de itens da reserva seja imutável.
	 */
	public CatalogReservationResult {
		items = List.copyOf(items);
	}
}
