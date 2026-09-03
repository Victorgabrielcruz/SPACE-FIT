package com.spacefit.catalog.infrastructure.persistence;

import com.spacefit.catalog.application.DuplicateCatalogValueException;
import com.spacefit.catalog.domain.category.DuplicateCategoryNameException;
import com.spacefit.catalog.domain.stock.Stock;
import com.spacefit.catalog.domain.stock.StockReference;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CatalogPersistenceAdaptersTest {
	@Test
	void stockAdapterUsesDedicatedOrderedPessimisticQuery() {
		SpringDataStockRepository springData = mock(SpringDataStockRepository.class);
		Stock stock = Stock.create(UUID.randomUUID(), UUID.randomUUID(), Instant.parse("2026-09-03T12:00:00Z"));
		when(springData.findByVariantIdsForUpdate(List.of(stock.productVariantId()))).thenReturn(List.of(new StockEntity(stock)));

		List<Stock> locked = new StockRepositoryAdapter(springData).findByVariantIdsForUpdate(List.of(stock.productVariantId()));

		assertEquals(stock.id(), locked.getFirst().id());
		verify(springData).findByVariantIdsForUpdate(List.of(stock.productVariantId()));
	}

	@Test
	void reservationReferenceUsesTransactionAdvisoryLockBeforeLookup() {
		SpringDataStockReservationRepository springData = mock(SpringDataStockReservationRepository.class);
		EntityManager entityManager = mock(EntityManager.class);
		Query query = mock(Query.class);
		StockReference reference = new StockReference("ORDER", UUID.randomUUID());
		when(entityManager.createNativeQuery("select pg_advisory_xact_lock(hashtextextended(:key, 0))")).thenReturn(query);
		when(query.setParameter("key", reference.type() + ':' + reference.id())).thenReturn(query);
		when(query.getSingleResult()).thenReturn(1L);
		when(springData.findByReferenceForUpdate(reference.type(), reference.id())).thenReturn(Optional.empty());

		new StockReservationRepositoryAdapter(springData, entityManager).findByReferenceForUpdate(reference);

		verify(query).getSingleResult();
		verify(springData).findByReferenceForUpdate(reference.type(), reference.id());
	}

	@Test
	void translatesKnownConstraintNamesToCatalogExceptions() {
		assertInstanceOf(DuplicateCategoryNameException.class,
				CatalogConstraintTranslator.translate(new DataIntegrityViolationException("uk_category_parent_name")));
		assertInstanceOf(DuplicateCatalogValueException.class,
				CatalogConstraintTranslator.translate(new DataIntegrityViolationException("uk_product_variant_sku")));
	}
}
