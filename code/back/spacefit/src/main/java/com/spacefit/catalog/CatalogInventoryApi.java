package com.spacefit.catalog;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Público boundary de estoque (inventory) do módulo Catalog, destinado exclusivamente à
 * orquestração do módulo Order. Concentra as operações de cotação de itens para pedido e o
 * ciclo de vida completo de uma reserva de estoque (reservar, consumir e liberar), sem expor
 * entidades JPA ou repositories internos do Catalog.
 */
public interface CatalogInventoryApi {

	/**
	 * Cota os itens solicitados para composição de um pedido, retornando preço, custo histórico
	 * e disponibilidade de estoque para cada variante requisitada.
	 *
	 * @param items itens (variante e quantidade) requisitados para o pedido
	 * @return cotações de pedido correspondentes aos itens informados
	 * @throws CatalogItemNotFoundException se algum item solicitado não puder ser localizado no catálogo
	 */
	List<CatalogOrderQuote> quoteForOrder(Collection<CatalogItemRequest> items);

	/**
	 * Reserva a quantidade de estoque solicitada para uma referência de negócio (ex: pedido),
	 * garantindo que o estoque disponível seja decrementado de forma idempotente.
	 *
	 * @param referenceType tipo da entidade de origem da reserva (ex: "ORDER")
	 * @param referenceId identificador da entidade de origem da reserva
	 * @param items itens (variante e quantidade) a serem reservados
	 * @param actorId identificador do ator responsável pela operação
	 * @param correlationId identificador de correlação usado para idempotência e rastreabilidade
	 * @return resultado da reserva de estoque, incluindo status e itens reservados
	 * @throws CatalogItemNotFoundException se algum item solicitado não puder ser localizado no catálogo
	 */
	CatalogReservationResult reserve(String referenceType, UUID referenceId,
			Collection<CatalogItemRequest> items, UUID actorId, UUID correlationId);

	/**
	 * Confirma o consumo definitivo de uma reserva de estoque previamente criada, efetivando a
	 * baixa da quantidade reservada.
	 *
	 * @param referenceType tipo da entidade de origem da reserva (ex: "ORDER")
	 * @param referenceId identificador da entidade de origem da reserva
	 * @param actorId identificador do ator responsável pela operação
	 * @param correlationId identificador de correlação usado para idempotência e rastreabilidade
	 * @return resultado atualizado da reserva de estoque, agora consumida
	 */
	CatalogReservationResult consumeReservation(String referenceType, UUID referenceId,
			UUID actorId, UUID correlationId);

	/**
	 * Libera uma reserva de estoque previamente criada, devolvendo a quantidade reservada ao
	 * estoque disponível.
	 *
	 * @param referenceType tipo da entidade de origem da reserva (ex: "ORDER")
	 * @param referenceId identificador da entidade de origem da reserva
	 * @param actorId identificador do ator responsável pela operação
	 * @param correlationId identificador de correlação usado para idempotência e rastreabilidade
	 * @return resultado atualizado da reserva de estoque, agora liberada
	 */
	CatalogReservationResult releaseReservation(String referenceType, UUID referenceId,
			UUID actorId, UUID correlationId);
}
