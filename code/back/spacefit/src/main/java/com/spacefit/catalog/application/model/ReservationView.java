package com.spacefit.catalog.application.model;

import com.spacefit.catalog.domain.stock.StockReservation;
import com.spacefit.catalog.domain.stock.StockReservationStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * View de leitura de uma reserva de estoque, expondo seu status e o ciclo de vida
 * (criação, consumo/efetivação ou liberação) junto com os itens reservados.
 *
 * <p>O construtor compacto torna a lista {@code items} imutável através de
 * {@link List#copyOf(java.util.Collection)}.</p>
 *
 * @param id identificador único da reserva
 * @param referenceType tipo do documento de referência que originou a reserva (ex.: pedido)
 * @param referenceId identificador do documento de referência que originou a reserva
 * @param status situação atual da reserva (ex.: ativa, consumida, liberada)
 * @param createdAt instante de criação da reserva
 * @param consumedAt instante em que a reserva foi consumida/efetivada, ou {@code null} se ainda não ocorreu
 * @param releasedAt instante em que a reserva foi liberada (cancelada), ou {@code null} se ainda não ocorreu
 * @param items lista de itens (variante e quantidade) reservados
 */
public record ReservationView(UUID id, String referenceType, UUID referenceId,
		StockReservationStatus status, Instant createdAt, Instant consumedAt, Instant releasedAt,
		List<StockItemInput> items) {

	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public ReservationView {
		items = List.copyOf(items);
	}

	/**
	 * Cria uma {@code ReservationView} a partir de uma entidade de domínio {@link StockReservation}.
	 *
	 * @param reservation entidade de reserva de estoque do domínio a ser convertida
	 * @return view correspondente à reserva informada
	 */
	public static ReservationView from(StockReservation reservation) {
		return new ReservationView(reservation.id(), reservation.referenceType(), reservation.referenceId(),
				reservation.status(), reservation.createdAt(), reservation.consumedAt(), reservation.releasedAt(),
				reservation.items().stream().map(item ->
						new StockItemInput(item.productVariantId(), item.quantity())).toList());
	}
}
