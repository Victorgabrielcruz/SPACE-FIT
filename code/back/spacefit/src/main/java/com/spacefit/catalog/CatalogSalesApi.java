package com.spacefit.catalog;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Boundary público do Catalog voltado ao ponto de venda (POS/Sales), oferecendo busca de itens,
 * precificação e consumo atômico de estoque para vendas de balcão.
 */
public interface CatalogSalesApi {

	/**
	 * Busca itens vendáveis do catálogo (por nome, SKU, código de barras ou label) para o
	 * operador de ponto de venda.
	 *
	 * @param query termo de busca informado pelo operador (nome, SKU, código de barras ou label)
	 * @param limit número máximo de resultados a serem retornados
	 * @return itens de venda correspondentes à busca, limitados pela quantidade informada
	 */
	List<CatalogSalesItem> search(String query, int limit);

	/**
	 * Cota preço, custo e disponibilidade dos itens solicitados para uma venda de balcão.
	 *
	 * @param items itens (variante e quantidade) a serem cotados
	 * @return itens de venda cotados, incluindo preço, custo e disponibilidade
	 * @throws CatalogItemNotFoundException se alguma variante solicitada não for encontrada
	 */
	List<CatalogSalesItem> quoteForSale(Collection<CatalogItemRequest> items);

	/**
	 * Consome de forma atômica o estoque dos itens vendidos em uma venda de balcão, registrando
	 * as respectivas movimentações de estoque.
	 *
	 * @param saleId identificador da venda de balcão que originou o consumo
	 * @param items itens (variante e quantidade) efetivamente vendidos
	 * @param actorId identificador do ator (operador) responsável pela venda
	 * @param correlationId identificador de correlação usado para idempotência e rastreabilidade
	 * @return movimentações de estoque geradas pelo consumo da venda
	 * @throws CatalogItemNotFoundException se alguma variante vendida não for encontrada
	 */
	List<CatalogInventoryMovement> consumeCounterSale(UUID saleId,
			Collection<CatalogItemRequest> items, UUID actorId, UUID correlationId);
}
