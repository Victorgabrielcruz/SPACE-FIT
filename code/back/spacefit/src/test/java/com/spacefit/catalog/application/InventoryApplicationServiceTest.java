package com.spacefit.catalog.application;

import com.spacefit.catalog.application.port.CatalogIdGenerator;
import com.spacefit.catalog.application.port.CatalogEventPublisher;
import com.spacefit.catalog.application.port.StockMovementRepository;
import com.spacefit.catalog.application.port.StockRepository;
import com.spacefit.catalog.application.port.CatalogSecurityContext;
import com.spacefit.catalog.domain.CatalogConflictException;
import com.spacefit.catalog.domain.DomainValidationException;
import com.spacefit.catalog.domain.stock.Stock;
import com.spacefit.catalog.domain.stock.StockMovement;
import com.spacefit.catalog.domain.stock.StockMovementType;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InventoryApplicationServiceTest {
    @Test
    void protectedTypesAreRejectedBeforeExistingRequestReplayOrAnyRepositoryLookup() {
        var stocks=mock(StockRepository.class);
        var movements=mock(StockMovementRepository.class);
        var service=service(stocks,movements,mock(CatalogIdGenerator.class));
        for(var type:java.util.List.of(StockMovementType.RETURN,StockMovementType.ONLINE_SALE_REVERSAL,
                StockMovementType.EXCHANGE_FULFILLMENT)) {
            assertThrows(DomainValidationException.class,()->service.record(UUID.randomUUID(),NOW,
                    UUID.randomUUID(),type,1,"RETURN_ITEM",UUID.randomUUID(),"forged"));
        }
        org.mockito.Mockito.verifyNoInteractions(stocks,movements);
    }

	private static final Instant NOW = Instant.parse("2026-09-03T10:00:00Z");

	@Test
	void recordsEntryAndPersistsStockWithMovement() {
		StockRepository stocks = mock(StockRepository.class);
		StockMovementRepository movements = mock(StockMovementRepository.class);
		CatalogIdGenerator ids = mock(CatalogIdGenerator.class);
		CatalogEventPublisher events = mock(CatalogEventPublisher.class);
		CatalogSecurityContext security = mock(CatalogSecurityContext.class);
		UUID actorId = UUID.randomUUID();
		when(security.requireActorId()).thenReturn(actorId);
		Stock stock = Stock.create(UUID.randomUUID(), UUID.randomUUID(), NOW);
		when(stocks.findByVariantIdForUpdate(stock.productVariantId())).thenReturn(Optional.of(stock));
		when(ids.generate()).thenReturn(UUID.randomUUID());
		when(stocks.save(stock)).thenReturn(stock);
		when(movements.save(any(StockMovement.class))).thenAnswer(invocation -> invocation.getArgument(0));

		var result = new InventoryApplicationService(stocks, movements, ids, events, security,
				Clock.fixed(NOW.plusSeconds(1), ZoneOffset.UTC)).record(stock.productVariantId(),
				StockMovementType.ENTRY, 10, null, null, null);

		assertEquals(10, stock.quantity());
		assertEquals(StockMovementType.ENTRY, result.type());
		verify(stocks).save(stock);
		verify(movements).save(any(StockMovement.class));
		verify(events).stockChanged(eq(stock), any(StockMovement.class));
	}

	@Test
	void rejectsReservationAndSaleThroughAdministrativeMovementMethod() {
		StockRepository stocks = mock(StockRepository.class);
		CatalogIdGenerator ids = mock(CatalogIdGenerator.class);
		Stock stock = Stock.create(UUID.randomUUID(), UUID.randomUUID(), NOW);
		when(stocks.findByVariantIdForUpdate(stock.productVariantId())).thenReturn(Optional.of(stock));
		when(ids.generate()).thenReturn(UUID.randomUUID());

		assertThrows(DomainValidationException.class, () -> service(stocks,
				mock(StockMovementRepository.class), ids).record(
				stock.productVariantId(), StockMovementType.ONLINE_SALE, 1,
				"ORDER", UUID.randomUUID(), null));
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
		CatalogSecurityContext security = mock(CatalogSecurityContext.class);
		when(security.requireActorId()).thenReturn(UUID.randomUUID());
		InventoryApplicationService service = new InventoryApplicationService(stocks, movements, ids,
				mock(CatalogEventPublisher.class), security,
				Clock.fixed(NOW.plusSeconds(2), ZoneOffset.UTC));

		service.adjust(stock.productVariantId(), 3, "Contagem");
		var view = service.updateMinimum(stock.productVariantId(), 3);

		assertEquals(3, view.quantity());
		assertEquals(3, view.minimumStock());
		verify(security).audit("STOCK_ADJUSTED", "STOCK", stock.id(), Map.of(
				"reason", "Contagem", "previousQuantity", "5", "newQuantity", "3",
				"productVariantId", stock.productVariantId().toString()));
	}

	@Test
	void returnsTheOriginalMovementForAnEquivalentIdempotentRetry() {
		StockRepository stocks = mock(StockRepository.class);
		StockMovementRepository movements = mock(StockMovementRepository.class);
		UUID requestId = UUID.randomUUID();
		UUID variantId = UUID.randomUUID();
		UUID actorId = UUID.randomUUID();
		Stock existingStock = Stock.create(UUID.randomUUID(), variantId, NOW);
		StockMovement existing = existingStock.entry(requestId, 4, "Nota fiscal 12", actorId,
				NOW.plusSeconds(1));
		when(movements.findById(requestId)).thenReturn(Optional.of(existing));

		var result = service(stocks, movements, mock(CatalogIdGenerator.class)).record(requestId,
				NOW, variantId, StockMovementType.ENTRY, 4, null, null, " Nota fiscal 12 ");

		assertEquals(requestId, result.id());
		verify(stocks, never()).findByVariantIdForUpdate(any());
		verify(movements, never()).save(any());
	}

	@Test
	void rejectsAChangeBasedOnAnOutdatedStockSnapshot() {
		StockRepository stocks = mock(StockRepository.class);
		StockMovementRepository movements = mock(StockMovementRepository.class);
		Stock stock = Stock.create(UUID.randomUUID(), UUID.randomUUID(), NOW);
		when(stocks.findByVariantIdForUpdate(stock.productVariantId())).thenReturn(Optional.of(stock));

		assertThrows(CatalogConflictException.class, () -> service(stocks, movements,
				mock(CatalogIdGenerator.class)).record(UUID.randomUUID(), NOW.minusSeconds(1),
				stock.productVariantId(), StockMovementType.ENTRY, 1, null, null, null));
		verify(stocks, never()).save(any());
		verify(movements, never()).save(any());
	}

	private static InventoryApplicationService service(StockRepository stocks,
			StockMovementRepository movements, CatalogIdGenerator ids) {
		CatalogSecurityContext security = mock(CatalogSecurityContext.class);
		when(security.requireActorId()).thenReturn(UUID.randomUUID());
		return new InventoryApplicationService(stocks, movements, ids,
				mock(CatalogEventPublisher.class), security,
				Clock.fixed(NOW.plusSeconds(1), ZoneOffset.UTC));
	}
}
