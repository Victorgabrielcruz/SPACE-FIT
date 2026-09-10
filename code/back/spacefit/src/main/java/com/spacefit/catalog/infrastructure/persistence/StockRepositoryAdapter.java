package com.spacefit.catalog.infrastructure.persistence;

import com.spacefit.catalog.application.port.StockRepository;
import com.spacefit.catalog.domain.stock.Stock;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Adapter (Hexagonal Architecture) que implementa o port {@link StockRepository} da camada de
 * application usando Spring Data JPA, incluindo bloqueio pessimista para operações concorrentes
 * de ajuste/reserva de estoque.
 */
@Repository
class StockRepositoryAdapter implements StockRepository {
	private final SpringDataStockRepository stocks;
	/** @param stocks repositório Spring Data de saldos */
	StockRepositoryAdapter(SpringDataStockRepository stocks) { this.stocks = stocks; }
	/**
	 * Implementa {@link StockRepository#findByVariantId(UUID)}.
	 *
	 * @param id identificador da variante de produto
	 * @return o estoque da variante, ou vazio se não existir
	 */
	@Override @Transactional(readOnly = true) public Optional<Stock> findByVariantId(UUID id) { return stocks.findByProductVariantId(id).map(CatalogPersistenceMapper::toDomain); }
	/**
	 * Implementa {@link StockRepository#findByVariantIdForUpdate(UUID)}, buscando o estoque com
	 * bloqueio pessimista para atualização.
	 *
	 * @param id identificador da variante de produto
	 * @return o estoque da variante, ou vazio se não existir
	 */
	@Override @Transactional public Optional<Stock> findByVariantIdForUpdate(UUID id) { return stocks.findByVariantIdForUpdate(id).map(CatalogPersistenceMapper::toDomain); }
	/**
	 * Implementa {@link StockRepository#findByVariantIds(Collection)}.
	 *
	 * @param ids identificadores das variantes de produto; se vazio ou {@code null}, retorna
	 *            lista vazia sem consultar o banco
	 * @return lista de estoques das variantes informadas
	 */
	@Override @Transactional(readOnly = true) public List<Stock> findByVariantIds(Collection<UUID> ids) { return ids == null || ids.isEmpty() ? List.of() : stocks.findByProductVariantIdIn(ids).stream().map(CatalogPersistenceMapper::toDomain).toList(); }
	/**
	 * Implementa {@link StockRepository#findByVariantIdsForUpdate(List)}, buscando os estoques
	 * com bloqueio pessimista para atualização, em ordem estável de variante para reduzir o
	 * risco de deadlocks.
	 *
	 * @param ids identificadores das variantes de produto; se vazio ou {@code null}, retorna
	 *            lista vazia sem consultar o banco
	 * @return lista de estoques das variantes informadas
	 */
	@Override @Transactional public List<Stock> findByVariantIdsForUpdate(List<UUID> ids) { return ids == null || ids.isEmpty() ? List.of() : stocks.findByVariantIdsForUpdate(ids).stream().map(CatalogPersistenceMapper::toDomain).toList(); }
	/**
	 * Implementa {@link StockRepository#findLowStock()}, retornando os estoques cuja
	 * quantidade disponível está no limite ou abaixo do estoque mínimo configurado.
	 *
	 * @return lista de estoques com nível baixo
	 */
	@Override @Transactional(readOnly = true) public List<Stock> findLowStock() {
		return stocks.findLowStock().stream().map(value -> Stock.restore(value.getId(),
				value.getProductVariantId(), value.getQuantity(), value.getReservedQuantity(),
				value.getMinimumStock(), value.getUpdatedAt())).toList();
	}
	/**
	 * Implementa {@link StockRepository#save(Stock)}.
	 *
	 * @param stock estoque a ser persistido
	 * @return o estoque persistido, com seu estado atualizado
	 */
	@Override @Transactional public Stock save(Stock stock) { return saveEntity(stock); }
	/**
	 * Implementa {@link StockRepository#saveAll(Collection)}, persistindo cada estoque
	 * individualmente através de {@link #saveEntity(Stock)}.
	 *
	 * @param source estoques a serem persistidos
	 * @return lista dos estoques persistidos
	 */
	@Override @Transactional public List<Stock> saveAll(Collection<Stock> source) { return source.stream().map(this::saveEntity).toList(); }
	/**
	 * Insere ou atualiza a entidade de estoque correspondente, traduzindo violações de
	 * integridade em exceções de domínio.
	 *
	 * @param stock estoque de domínio a ser persistido
	 * @return o estoque persistido, com seu estado atualizado
	 * @throws RuntimeException traduzida por {@link CatalogConstraintTranslator} quando a
	 *                          persistência viola uma restrição de integridade (por exemplo,
	 *                          estoque duplicado para a mesma variante)
	 */
	private Stock saveEntity(Stock stock) {
		StockEntity entity = stocks.findById(stock.id()).map(existing -> { existing.apply(stock); return existing; }).orElseGet(() -> new StockEntity(stock));
		try { return CatalogPersistenceMapper.toDomain(stocks.saveAndFlush(entity)); }
		catch (DataIntegrityViolationException failure) { throw CatalogConstraintTranslator.translate(failure); }
	}
}
