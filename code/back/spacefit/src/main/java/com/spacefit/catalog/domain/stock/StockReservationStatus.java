package com.spacefit.catalog.domain.stock;

/**
 * Estados possíveis do ciclo de vida de uma {@link StockReservation}. Uma reserva
 * nasce em {@code RESERVED} e transita, de forma irreversível, para exatamente
 * um dos estados terminais {@code CONSUMED} ou {@code RELEASED}.
 */
public enum StockReservationStatus {
	/** Reserva ativa: unidades estão reservadas, aguardando consumo ou liberação. */
	RESERVED,
	/** Reserva efetivada: as unidades reservadas foram consumidas (ex.: venda concluída). */
	CONSUMED,
	/** Reserva desfeita: as unidades reservadas foram devolvidas à disponibilidade, sem consumo. */
	RELEASED
}
