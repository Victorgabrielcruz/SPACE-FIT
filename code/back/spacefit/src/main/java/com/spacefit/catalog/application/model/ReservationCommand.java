package com.spacefit.catalog.application.model;

import java.util.List;
import java.util.UUID;

/**
 * Comando de entrada para criação de uma reserva de estoque, vinculada a um documento de
 * referência externo (ex.: pedido de venda) que originou a necessidade de reserva.
 *
 * <p>O construtor compacto torna a lista {@code items} imutável quando não nula, através de
 * {@link List#copyOf(java.util.Collection)}.</p>
 *
 * @param referenceType tipo do documento de referência que originou a reserva (ex.: pedido)
 * @param referenceId identificador do documento de referência que originou a reserva
 * @param items lista de itens (variante e quantidade) a serem reservados
 * @param actorId identificador do usuário/ator responsável por solicitar a reserva
 */
public record ReservationCommand(String referenceType, UUID referenceId,
		List<StockItemInput> items, UUID actorId) {

	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public ReservationCommand {
		items = items == null ? null : List.copyOf(items);
	}
}
