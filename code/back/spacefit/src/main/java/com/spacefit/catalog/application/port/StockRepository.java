package com.spacefit.catalog.application.port;

import com.spacefit.catalog.domain.stock.Stock;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Port de saída (outbound) que abstrai a persistência do saldo de estoque das variantes de
 * produto, implementado por um adapter JPA na camada de infraestrutura.
 */
public interface StockRepository {

	/**
	 * Busca o registro de estoque de uma variante.
	 *
	 * @param variantId identificador da variante (SKU)
	 * @return o estoque encontrado, ou {@link Optional#empty()} caso não exista
	 */
	Optional<Stock> findByVariantId(UUID variantId);

	/**
	 * Busca o registro de estoque de uma variante aplicando bloqueio pessimista, garantindo
	 * consistência em operações concorrentes de reserva/baixa de estoque.
	 *
	 * @param variantId identificador da variante (SKU)
	 * @return o estoque encontrado, ou {@link Optional#empty()} caso não exista
	 */
	Optional<Stock> findByVariantIdForUpdate(UUID variantId);

	/**
	 * Busca os registros de estoque de um conjunto de variantes.
	 *
	 * @param variantIds identificadores das variantes (SKUs) a buscar
	 * @return lista de registros de estoque correspondentes às variantes informadas
	 */
	List<Stock> findByVariantIds(Collection<UUID> variantIds);

	/**
	 * Busca os registros de estoque de um conjunto de variantes aplicando bloqueio pessimista,
	 * respeitando a ordem informada para evitar deadlocks em operações concorrentes.
	 *
	 * @param orderedVariantIds identificadores das variantes (SKUs), previamente ordenados
	 * @return lista de registros de estoque correspondentes às variantes informadas
	 */
	List<Stock> findByVariantIdsForUpdate(List<UUID> orderedVariantIds);

	/**
	 * Busca todos os registros de estoque atualmente abaixo do limiar mínimo configurado.
	 *
	 * @return lista de registros de estoque em situação de estoque baixo
	 */
	List<Stock> findLowStock();

	/**
	 * Persiste (cria ou atualiza) um registro de estoque.
	 *
	 * @param stock registro de estoque a ser persistido
	 * @return o registro de estoque persistido, com seus dados atualizados
	 */
	Stock save(Stock stock);

	/**
	 * Persiste um conjunto de registros de estoque em lote.
	 *
	 * @param stocks registros de estoque a serem persistidos
	 * @return os registros de estoque persistidos, com seus dados atualizados
	 */
	List<Stock> saveAll(Collection<Stock> stocks);
}
