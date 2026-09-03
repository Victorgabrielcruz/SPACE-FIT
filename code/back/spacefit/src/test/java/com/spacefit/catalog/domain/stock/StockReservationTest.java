package com.spacefit.catalog.domain.stock;

import com.spacefit.catalog.domain.DomainValidationException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StockReservationTest {

	private static final Instant NOW = Instant.parse("2026-09-03T00:00:00Z");

	@Test
	void groupsDuplicateVariantsAndValidatesIdempotentRetry() {
		UUID variantA = UUID.randomUUID();
		UUID variantB = UUID.randomUUID();
		StockReservation reservation = reservation(List.of(
				new StockReservationItem(variantA, 1),
				new StockReservationItem(variantB, 2),
				new StockReservationItem(variantA, 3)));

		assertEquals(2, reservation.items().size());
		assertEquals(4, reservation.items().stream()
				.filter(item -> item.productVariantId().equals(variantA)).findFirst().orElseThrow().quantity());
		reservation.requireCompatible(List.of(
				new StockReservationItem(variantA, 4), new StockReservationItem(variantB, 2)));
		assertThrows(ReservationConflictException.class,
				() -> reservation.requireCompatible(List.of(new StockReservationItem(variantA, 1))));
	}

	@Test
	void consumeAndReleaseAreIdempotentButOppositeTerminalTransitionConflicts() {
		StockReservation consumed = reservation(List.of(item()));
		assertTrue(consumed.consume(NOW.plusSeconds(1)));
		assertFalse(consumed.consume(NOW.plusSeconds(2)));
		assertThrows(ReservationConflictException.class, () -> consumed.release(NOW.plusSeconds(2)));

		StockReservation released = reservation(List.of(item()));
		assertTrue(released.release(NOW.plusSeconds(1)));
		assertFalse(released.release(NOW.plusSeconds(2)));
		assertThrows(ReservationConflictException.class, () -> released.consume(NOW.plusSeconds(2)));
	}

	@Test
	void validatesItemsAndRestoredTerminalTimestamps() {
		assertThrows(DomainValidationException.class,
				() -> reservation(List.of()));
		assertThrows(DomainValidationException.class,
				() -> new StockReservationItem(UUID.randomUUID(), 0));
		assertThrows(DomainValidationException.class, () -> StockReservation.restore(
				UUID.randomUUID(), new StockReference("ORDER", UUID.randomUUID()),
				StockReservationStatus.CONSUMED, NOW, null, null, List.of(item())));
	}

	private static StockReservation reservation(List<StockReservationItem> items) {
		return StockReservation.create(UUID.randomUUID(),
				new StockReference("ORDER", UUID.randomUUID()), items, NOW);
	}

	private static StockReservationItem item() {
		return new StockReservationItem(UUID.randomUUID(), 1);
	}
}
