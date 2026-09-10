package com.spacefit.catalog.domain.stock;

import com.spacefit.catalog.domain.DomainValidationException;

import java.util.Objects;
import java.util.UUID;

/**
 * Item de uma {@link StockReservation}, representando a quantidade reservada de
 * uma variante de produto específica dentro de uma reserva. Após normalização,
 * cada variante aparece no máximo uma vez por reserva.
 *
 * @param productVariantId identificador da variante de produto reservada
 * @param quantity quantidade reservada, deve ser positiva
 */
public record StockReservationItem(UUID productVariantId, long quantity) {

	/**
	 * Valida os componentes do item ao construir o record.
	 *
	 * @throws DomainValidationException se o id da variante for nulo ou a
	 *         quantidade não for positiva
	 */
	public StockReservationItem {
		Objects.requireNonNull(productVariantId, "Reservation item variant id is required");
		if (quantity <= 0) {
			throw new DomainValidationException("Reservation item quantity must be positive");
		}
	}
}
