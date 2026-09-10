package com.spacefit.catalog.application.port;

import com.spacefit.catalog.domain.product.Product;
import com.spacefit.catalog.domain.stock.Stock;
import com.spacefit.catalog.domain.stock.StockMovement;
import com.spacefit.catalog.domain.stock.StockReservation;

/**
 * Port de saída (outbound) que abstrai a publicação de eventos de domínio do módulo de
 * catálogo (produtos, categorias e estoque), implementado por um adapter na camada de
 * infraestrutura (ex.: publicação em um barramento de eventos/mensageria).
 */
public interface CatalogEventPublisher {
	/**
	 * Publica o evento de que a estrutura de categorias foi alterada (criação, edição, remoção
	 * ou reordenação).
	 *
	 * @param changedAt instante em que a alteração ocorreu
	 */
	void categoriesChanged(java.time.Instant changedAt);

	/**
	 * Publica o evento de exclusão de uma categoria.
	 *
	 * @param categoryId identificador da categoria removida
	 * @param actorId identificador do usuário/ator responsável pela remoção
	 * @param deletedAt instante em que a remoção ocorreu
	 */
	void categoryDeleted(java.util.UUID categoryId, java.util.UUID actorId, java.time.Instant deletedAt);

	/**
	 * Publica o evento de criação de um novo produto.
	 *
	 * @param product produto recém-criado
	 */
	void productCreated(Product product);

	/**
	 * Publica o evento de ativação de um produto.
	 *
	 * @param product produto ativado
	 */
	void productActivated(Product product);

	/**
	 * Publica o evento de desativação de um produto.
	 *
	 * @param product produto desativado
	 * @param reason motivo da desativação
	 */
	void productDeactivated(Product product, String reason);

	/**
	 * Publica o evento de exclusão de um produto.
	 *
	 * @param product produto removido
	 * @param actorId identificador do usuário/ator responsável pela remoção
	 */
	void productDeleted(Product product, java.util.UUID actorId);

	/**
	 * Publica o evento de alteração no saldo de estoque, referenciando a movimentação que a originou.
	 *
	 * @param stock estado atualizado do estoque
	 * @param movement movimentação de estoque que originou a alteração
	 */
	void stockChanged(Stock stock, StockMovement movement);

	/**
	 * Publica o evento de criação de uma reserva de estoque.
	 *
	 * @param reservation reserva de estoque criada
	 */
	void stockReserved(StockReservation reservation);

	/**
	 * Publica o evento de liberação (cancelamento) de uma reserva de estoque.
	 *
	 * @param reservation reserva de estoque liberada
	 * @param reasonCode código do motivo da liberação
	 */
	void stockReleased(StockReservation reservation, String reasonCode);
}
