package com.spacefit.catalog.application;

import com.spacefit.catalog.application.port.CatalogIdGenerator;
import com.spacefit.catalog.application.port.CatalogEventPublisher;
import com.spacefit.catalog.application.port.StockMovementRepository;
import com.spacefit.catalog.application.port.StockRepository;
import com.spacefit.catalog.domain.DomainValidationException;
import com.spacefit.catalog.domain.stock.Stock;
import com.spacefit.catalog.domain.stock.StockMovement;
import com.spacefit.catalog.domain.stock.StockMovementType;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InventoryApplicationServiceTest {

	private static final Instant NOW = Instant.parse("2026-09-03T10:00:00Z");

	@Test
	void recordsEntryAndPersistsStockWithMovement() {
		StockRepository stocks = mock(StockRepository.class);
		StockMovementRepository movements = mock(StockMovementRepository.class);
		CatalogIdGenerator ids = mock(CatalogIdGenerator.class);
		CatalogEventPublisher events = mock(CatalogEventPublisher.class);
		Stock stock = Stock.create(UUID.randomUUID(), UUID.randomUUID(), NOW);
		when(stocks.findByVariantIdForUpdate(stock.productVariantId())).thenReturn(Optional.of(stock));
		when(ids.generate()).thenReturn(UUID.randomUUID());
		when(stocks.save(stock)).thenReturn(stock);
		when(movements.save(any(StockMovement.class))).thenAnswer(invocation -> invocation.getArgument(0));

		var result = new InventoryApplicationService(stocks, movements, ids, events,
				Clock.fixed(NOW.plusSeconds(1), ZoneOffset.UTC)).record(stock.productVariantId(),
				StockMovementType.ENTRY, 10, null, null, null, UUID.randomUUID());

		assertEquals(10, stock.quantity());
		assertEquals(StockMovementType.ENTRY, result.type());
		verify(stocks).save(stock);
		verify(movements).save(any(StockMovement.class));
		verify(events).stockChanged(eq(stock), any(StockMovement.class));
	}

	@Test
	void rejectsReservationAndSaleThroughAdministrativeMovementMethod() {
		StockRepository stocks = mock(StockRepository.class);
		Stock stock = Stock.create(UUID.randomUUID(), UUID.randomUUID(), NOW);
		when(stocks.findByVariantIdForUpdate(stock.productVariantId())).thenReturn(Optional.of(stock));

		assertThrows(DomainValidationException.class, () -> service(stocks,
				mock(StockMovementRepository.class), mock(CatalogIdGenerator.class)).record(
				stock.productVariantId(), StockMovementType.ONLINE_SALE, 1,
				"ORDER", UUID.randomUUID(), null, UUID.randomUUID()));
	}

	@Test
	void adjustmentAndMinimumUpdateUseLockedStock() {
		StockRepository stocks = mock(StockRepository.class);
		StockMovementRepository movements = mock(StockMovementRepository.class);
		CatalogIdGenerator ids = mock(CatalogIdGenerator.class);
		Stock stock = Stock.create(UUID.randomUUID(), UUID.randomUUID(), NOW);
		stock.entry(UUID.randomUUID(), 5, null, NOW.plusSeconds(1));
		when(stocks.findByVariantIdForUpdate(stock.productVariantId())).thenReturn(Optional.of(stock));
		when(ids.generate()).thenReturn(UUID.randomUUID());
		when(stocks.save(stock)).thenReturn(stock);
		when(movements.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
		InventoryApplicationService service = new InventoryApplicationService(stocks, movements, ids,
				mock(CatalogEventPublisher.class),
				Clock.fixed(NOW.plusSeconds(2), ZoneOffset.UTC));

		service.adjust(stock.productVariantId(), 3, "Contagem", UUID.randomUUID());
		var view = service.updateMinimum(stock.productVariantId(), 3);

		assertEquals(3, view.quantity());
		assertEquals(3, view.minimumStock());
	}

	private static InventoryApplicationService service(StockRepository stocks,
			StockMovementRepository movements, CatalogIdGenerator ids) {
		return new InventoryApplicationService(stocks, movements, ids,
				mock(CatalogEventPublisher.class),
				Clock.fixed(NOW.plusSeconds(1), ZoneOffset.UTC));
	}
}
