package com.spacefit.catalog.application.port;

import com.spacefit.catalog.application.model.MovementSearchCriteria;
import com.spacefit.catalog.application.model.PageRequest;
import com.spacefit.catalog.application.model.PageResult;
import com.spacefit.catalog.domain.stock.StockMovement;
import com.spacefit.catalog.domain.stock.StockReference;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Port de saída (outbound) que abstrai a persistência e consulta do histórico de
 * movimentações de estoque (auditoria), implementado por um adapter JPA na camada de infraestrutura.
 */
public interface StockMovementRepository {
	/**
	 * Busca uma movimentação de estoque pelo identificador.
	 *
	 * @param id identificador da movimentação
	 * @return a movimentação encontrada, ou {@link Optional#empty()} caso não exista
	 */
	Optional<StockMovement> findById(UUID id);

	/**
	 * Persiste uma nova movimentação de estoque.
	 *
	 * @param movement movimentação a ser persistida
	 * @return a movimentação persistida, com seus dados atualizados
	 */
	StockMovement save(StockMovement movement);

	/**
	 * Persiste um conjunto de movimentações de estoque em lote.
	 *
	 * @param movements movimentações a serem persistidas
	 * @return as movimentações persistidas, com seus dados atualizados
	 */
	List<StockMovement> saveAll(Collection<StockMovement> movements);

	/**
	 * Busca todas as movimentações associadas a um documento de referência (ex.: pedido, reserva).
	 *
	 * @param reference referência do documento externo que originou as movimentações
	 * @return lista de movimentações associadas à referência informada
	 */
	List<StockMovement> findByReference(StockReference reference);

	/**
	 * Busca movimentações de estoque de forma paginada, aplicando os filtros informados.
	 *
	 * @param criteria critérios de busca a serem aplicados
	 * @param pageRequest parâmetros de paginação (página e tamanho)
	 * @return página com as movimentações encontradas
	 */
	PageResult<StockMovement> search(MovementSearchCriteria criteria, PageRequest pageRequest);
}
