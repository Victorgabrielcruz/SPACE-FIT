package com.spacefit.catalog.event;

import java.util.UUID;

/**
 * Item individual de uma reserva de estoque, carregado dentro dos payloads de
 * {@link StockReservedPayload} e {@link StockReleasedPayload}.
 *
 * @param productVariantId identificador da variante de produto reservada/liberada
 * @param quantity quantidade reservada/liberada, deve ser positiva
 */
public record StockReservationItemPayload(UUID productVariantId, long quantity) {
	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public StockReservationItemPayload {
		productVariantId = CatalogEventSupport.required(productVariantId, "Variant id is required");
		if (quantity <= 0) throw new IllegalArgumentException("Reserved quantity must be positive");
	}
}
