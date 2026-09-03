package com.spacefit.catalog.application;

import com.spacefit.catalog.application.model.ReservationCommand;
import com.spacefit.catalog.application.model.StockItemInput;
import com.spacefit.catalog.application.port.CatalogIdGenerator;
import com.spacefit.catalog.application.port.CatalogEventPublisher;
import com.spacefit.catalog.application.port.StockMovementRepository;
import com.spacefit.catalog.application.port.StockRepository;
import com.spacefit.catalog.application.port.StockReservationRepository;
import com.spacefit.catalog.domain.stock.InsufficientStockException;
import com.spacefit.catalog.domain.stock.Stock;
import com.spacefit.catalog.domain.stock.StockMovement;
import com.spacefit.catalog.domain.stock.StockReference;
import com.spacefit.catalog.domain.stock.StockReservation;
import com.spacefit.catalog.domain.stock.StockReservationStatus;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class StockReservationApplicationServiceTest {

	private static final Instant NOW = Instant.parse("2026-09-03T10:00:00Z");

	@Test
	void reservesAllStocksInSortedOrderAndPersistsMovements() {
		Fixtures fixtures = new Fixtures();
		UUID variantA = new UUID(0, 2);
		UUID variantB = new UUID(0, 1);
		Stock stockA = stocked(variantA, 5);
		Stock stockB = stocked(variantB, 5);
		when(fixtures.stocks.findByVariantIdsForUpdate(List.of(variantB, variantA)))
				.thenReturn(List.of(stockB, stockA));
		when(fixtures.reservations.findByReferenceForUpdate(any())).thenReturn(Optional.empty());
		when(fixtures.reservations.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
		ReservationCommand command = new ReservationCommand("ORDER", UUID.randomUUID(), List.of(
				new StockItemInput(variantA, 2), new StockItemInput(variantB, 1)), null);

		var result = fixtures.service.reserve(command);

		assertEquals(StockReservationStatus.RESERVED, result.status());
		assertEquals(2, stockA.reservedQuantity());
		assertEquals(1, stockB.reservedQuantity());
		verify(fixtures.movements).saveAll(org.mockito.ArgumentMatchers.argThat(value -> value.size() == 2));
		verify(fixtures.events).stockReserved(any(StockReservation.class));
		verify(fixtures.events, org.mockito.Mockito.times(2)).stockChanged(any(Stock.class), any(StockMovement.class));
	}

	@Test
	void validatesEveryBalanceBeforeMutatingAnyStock() {
		Fixtures fixtures = new Fixtures();
		UUID variantA = new UUID(0, 1);
		UUID variantB = new UUID(0, 2);
		Stock enough = stocked(variantA, 5);
		Stock insufficient = stocked(variantB, 1);
		when(fixtures.reservations.findByReferenceForUpdate(any())).thenReturn(Optional.empty());
		when(fixtures.stocks.findByVariantIdsForUpdate(List.of(variantA, variantB)))
				.thenReturn(List.of(enough, insufficient));

		assertThrows(InsufficientStockException.class, () -> fixtures.service.reserve(
				new ReservationCommand("ORDER", UUID.randomUUID(), List.of(
						new StockItemInput(variantA, 2), new StockItemInput(variantB, 2)), null)));
		assertEquals(0, enough.reservedQuantity());
		assertEquals(0, insufficient.reservedQuantity());
		verify(fixtures.movements, never()).saveAll(any());
	}

	@Test
	void identicalReservationRetryReturnsExistingWithoutNewMovements() {
		Fixtures fixtures = new Fixtures();
		UUID variantId = UUID.randomUUID();
		UUID referenceId = UUID.randomUUID();
		StockReservation existing = StockReservation.create(UUID.randomUUID(),
				new StockReference("ORDER", referenceId),
				List.of(new com.spacefit.catalog.domain.stock.StockReservationItem(variantId, 2)), NOW);
		when(fixtures.reservations.findByReferenceForUpdate(any())).thenReturn(Optional.of(existing));

		var result = fixtures.service.reserve(new ReservationCommand("ORDER", referenceId,
				List.of(new StockItemInput(variantId, 2)), null));

		assertEquals(existing.id(), result.id());
		verify(fixtures.stocks, never()).findByVariantIdsForUpdate(any());
		verify(fixtures.events, never()).stockReserved(any());
	}

	@Test
	void counterSaleRetryDoesNotConsumeStockTwice() {
		Fixtures fixtures = new Fixtures();
		UUID variantId = UUID.randomUUID();
		UUID saleId = UUID.randomUUID();
		Stock stock = stocked(variantId, 5);
		when(fixtures.movements.findByReference(any())).thenReturn(List.of());
		when(fixtures.stocks.findByVariantIdsForUpdate(List.of(variantId))).thenReturn(List.of(stock));

		var first = fixtures.service.consumeCounterSale(saleId,
				List.of(new StockItemInput(variantId, 2)), null);
		when(fixtures.movements.findByReference(any())).thenReturn(List.of(
				com.spacefit.catalog.domain.stock.StockMovement.record(first.getFirst().id(), variantId,
						com.spacefit.catalog.domain.stock.StockMovementType.COUNTER_SALE, 2,
						5, 3, 0, 0, "COUNTER_SALE", saleId, null, null, NOW.plusSeconds(2))));
		clearInvocations(fixtures.events);
		fixtures.service.consumeCounterSale(saleId, List.of(new StockItemInput(variantId, 2)), null);

		assertEquals(3, stock.quantity());
		verifyNoInteractions(fixtures.events);
	}

	private static Stock stocked(UUID variantId, long amount) {
		Stock stock = Stock.create(UUID.randomUUID(), variantId, NOW);
		stock.entry(UUID.randomUUID(), amount, null, NOW.plusSeconds(1));
		return stock;
	}

	private static final class Fixtures {
		final StockReservationRepository reservations = mock(StockReservationRepository.class);
		final StockRepository stocks = mock(StockRepository.class);
		final StockMovementRepository movements = mock(StockMovementRepository.class);
		final CatalogIdGenerator ids = mock(CatalogIdGenerator.class);
		final CatalogEventPublisher events = mock(CatalogEventPublisher.class);
		final StockReservationApplicationService service;

		Fixtures() {
			when(ids.generate()).thenAnswer(invocation -> UUID.randomUUID());
			when(stocks.saveAll(any())).thenAnswer(invocation -> List.copyOf((Collection<Stock>) invocation.getArgument(0)));
			when(movements.saveAll(any())).thenAnswer(invocation -> List.copyOf((Collection<StockMovement>) invocation.getArgument(0)));
			service = new StockReservationApplicationService(reservations, stocks, movements, ids, events,
					Clock.fixed(NOW.plusSeconds(2), ZoneOffset.UTC));
		}
	}
}
