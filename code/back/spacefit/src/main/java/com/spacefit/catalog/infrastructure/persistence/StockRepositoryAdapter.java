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

@Repository
class StockRepositoryAdapter implements StockRepository {
	private final SpringDataStockRepository stocks;
	StockRepositoryAdapter(SpringDataStockRepository stocks) { this.stocks = stocks; }
	@Override @Transactional(readOnly = true) public Optional<Stock> findByVariantId(UUID id) { return stocks.findByProductVariantId(id).map(CatalogPersistenceMapper::toDomain); }
	@Override @Transactional public Optional<Stock> findByVariantIdForUpdate(UUID id) { return stocks.findByVariantIdForUpdate(id).map(CatalogPersistenceMapper::toDomain); }
	@Override @Transactional(readOnly = true) public List<Stock> findByVariantIds(Collection<UUID> ids) { return ids == null || ids.isEmpty() ? List.of() : stocks.findByProductVariantIdIn(ids).stream().map(CatalogPersistenceMapper::toDomain).toList(); }
	@Override @Transactional public List<Stock> findByVariantIdsForUpdate(List<UUID> ids) { return ids == null || ids.isEmpty() ? List.of() : stocks.findByVariantIdsForUpdate(ids).stream().map(CatalogPersistenceMapper::toDomain).toList(); }
	@Override @Transactional(readOnly = true) public List<Stock> findLowStock() {
		return stocks.findLowStock().stream().map(value -> Stock.restore(value.getId(),
				value.getProductVariantId(), value.getQuantity(), value.getReservedQuantity(),
				value.getMinimumStock(), value.getUpdatedAt())).toList();
	}
	@Override @Transactional public Stock save(Stock stock) { return saveEntity(stock); }
	@Override @Transactional public List<Stock> saveAll(Collection<Stock> source) { return source.stream().map(this::saveEntity).toList(); }
	private Stock saveEntity(Stock stock) {
		StockEntity entity = stocks.findById(stock.id()).map(existing -> { existing.apply(stock); return existing; }).orElseGet(() -> new StockEntity(stock));
		try { return CatalogPersistenceMapper.toDomain(stocks.saveAndFlush(entity)); }
		catch (DataIntegrityViolationException failure) { throw CatalogConstraintTranslator.translate(failure); }
	}
}
