package com.spacefit.catalog.domain.stock;

import com.spacefit.catalog.domain.CatalogConflictException;

/**
 * Exceção lançada quando uma operação sobre uma {@link StockReservation} entra em
 * conflito com seu estado atual, como consumir uma reserva já liberada, liberar
 * uma reserva já consumida, ou reenviar uma reserva com um conjunto de itens
 * diferente do originalmente registrado.
 */
public final class ReservationConflictException extends CatalogConflictException {

	/**
	 * Cria a exceção de conflito de reserva com a mensagem descritiva do problema.
	 *
	 * @param message descrição do conflito de reserva detectado
	 */
	public ReservationConflictException(String message) {
		super(message);
	}
}
