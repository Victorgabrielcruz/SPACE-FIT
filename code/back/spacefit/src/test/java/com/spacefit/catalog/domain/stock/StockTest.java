package com.spacefit.catalog.domain.stock;

import com.spacefit.catalog.domain.DomainValidationException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StockTest {

	private static final Instant NOW = Instant.parse("2026-09-03T00:00:00Z");
	private static final UUID ACTOR = UUID.randomUUID();

	@Test
	void startsEmptyAndEntryCreatesImmutableSnapshots() {
		Stock stock = stock();
		assertEquals(0, stock.availableQuantity());
		assertTrue(stock.lowStock());

		StockMovement movement = stock.entry(UUID.randomUUID(), 10, ACTOR, NOW.plusSeconds(1));

		assertEquals(StockMovementType.ENTRY, movement.type());
		assertEquals(0, movement.previousQuantity());
		assertEquals(10, movement.newQuantity());
		assertEquals(10, stock.quantity());
		assertEquals(10, stock.availableQuantity());
	}

	@Test
	void reservationConsumptionAndReleaseMaintainPhysicalAndReservedBalances() {
		Stock stock = stocked(10);
		StockReference order = new StockReference("order", UUID.randomUUID());

		StockMovement reserved = stock.reserve(UUID.randomUUID(), 4, order, null, NOW.plusSeconds(2));
		assertEquals(10, stock.quantity());
		assertEquals(4, stock.reservedQuantity());
		assertEquals(StockMovementType.RESERVATION, reserved.type());

		StockMovement sale = stock.consumeReservation(UUID.randomUUID(), 3, order, null, NOW.plusSeconds(3));
		assertEquals(7, stock.quantity());
		assertEquals(1, stock.reservedQuantity());
		assertEquals(StockMovementType.ONLINE_SALE, sale.type());

		stock.releaseReservation(UUID.randomUUID(), 1, order, null, NOW.plusSeconds(4));
		assertEquals(7, stock.quantity());
		assertEquals(0, stock.reservedQuantity());
	}

	@Test
	void counterSaleAndDamageCannotConsumeReservedUnits() {
		Stock stock = stocked(5);
		StockReference order = new StockReference("ORDER", UUID.randomUUID());
		stock.reserve(UUID.randomUUID(), 4, order, null, NOW.plusSeconds(2));

		assertThrows(InsufficientStockException.class,
				() -> stock.consumeCounterSale(UUID.randomUUID(), 2,
						new StockReference("COUNTER_SALE", UUID.randomUUID()), ACTOR, NOW.plusSeconds(3)));
		assertThrows(InsufficientStockException.class,
				() -> stock.recordDamage(UUID.randomUUID(), 2, "Avaria", ACTOR, NOW.plusSeconds(3)));
	}

	@Test
	void manualExitUsesAvailableStockAndRequiresAReason() {
		Stock stock = stocked(5);
		stock.reserve(UUID.randomUUID(), 3, new StockReference("ORDER", UUID.randomUUID()),
				ACTOR, NOW.plusSeconds(2));

		assertThrows(InsufficientStockException.class, () -> stock.manualExit(UUID.randomUUID(), 3,
				"Uso interno", ACTOR, NOW.plusSeconds(3)));
		assertThrows(DomainValidationException.class, () -> stock.manualExit(UUID.randomUUID(), 1,
				null, ACTOR, NOW.plusSeconds(3)));
		StockMovement movement = stock.manualExit(UUID.randomUUID(), 2, "Uso interno", ACTOR,
				NOW.plusSeconds(3));

		assertEquals(StockMovementType.MANUAL_EXIT, movement.type());
		assertEquals(3, stock.quantity());
		assertEquals(3, stock.reservedQuantity());
	}

	@Test
	void damageAndCounterSaleCreateTheExpectedSnapshots() {
		Stock damaged = stocked(5);
		StockMovement damage = damaged.recordDamage(UUID.randomUUID(), 2, "Avaria", ACTOR,
				NOW.plusSeconds(2));
		assertEquals(5, damage.previousQuantity());
		assertEquals(3, damage.newQuantity());
		assertEquals(StockMovementType.DAMAGE, damage.type());

		Stock sold = stocked(5);
		StockMovement sale = sold.consumeCounterSale(UUID.randomUUID(), 2,
				new StockReference("COUNTER_SALE", UUID.randomUUID()), ACTOR, NOW.plusSeconds(2));
		assertEquals(5, sale.previousQuantity());
		assertEquals(3, sale.newQuantity());
		assertEquals(0, sale.newReservedQuantity());
		assertEquals(StockMovementType.COUNTER_SALE, sale.type());
	}

	@Test
	void returnDamageAndAdjustmentEnforceReasonsAndReservedFloor() {
		Stock stock = stocked(5);
		assertThrows(DomainValidationException.class,
				() -> stock.recordDamage(UUID.randomUUID(), 1, null, ACTOR, NOW.plusSeconds(2)));
		assertEquals(5, stock.quantity(), "failed movement must not mutate stock");

        stock.returnStock(UUID.randomUUID(), 2, StockReference.returnItem(UUID.randomUUID()),
				"Troca", ACTOR, NOW.plusSeconds(2));
		assertEquals(7, stock.quantity());
		stock.adjust(UUID.randomUUID(), 3, "Contagem física", ACTOR, NOW.plusSeconds(3));
		assertEquals(3, stock.quantity());
		assertThrows(DomainValidationException.class,
				() -> stock.adjust(UUID.randomUUID(), 3, "Sem mudança", ACTOR, NOW.plusSeconds(4)));
	}

	@Test
	void validatesMovementTypeSemanticsIndependently() {
		assertThrows(DomainValidationException.class, () -> StockMovement.record(
				UUID.randomUUID(), UUID.randomUUID(), StockMovementType.ENTRY, 2,
				0, 1, 0, 0, null, null, null, ACTOR, NOW));
		assertThrows(DomainValidationException.class, () -> StockMovement.record(
				UUID.randomUUID(), UUID.randomUUID(), StockMovementType.ADJUSTMENT, 1,
				2, 3, 0, 0, null, null, null, ACTOR, NOW));
		assertThrows(DomainValidationException.class, () -> StockMovement.record(
				UUID.randomUUID(), UUID.randomUUID(), StockMovementType.ENTRY, 1,
				0, 1, 0, 0, "ORDER", UUID.randomUUID(), null, ACTOR, NOW));
		assertThrows(DomainValidationException.class, () -> StockMovement.record(
				UUID.randomUUID(), UUID.randomUUID(), StockMovementType.RESERVATION, 1,
				1, 1, 0, 1, "ORDER", UUID.randomUUID(), "unexpected", ACTOR, NOW));
	}

	@Test
	void minimumStockUsesAvailableQuantity() {
		Stock stock = stocked(3);
		stock.updateMinimumStock(2, NOW.plusSeconds(2));
		assertFalse(stock.lowStock());
		stock.reserve(UUID.randomUUID(), 1, new StockReference("ORDER", UUID.randomUUID()),
				null, NOW.plusSeconds(3));
		assertTrue(stock.lowStock());
	}

	private static Stock stock() {
		return Stock.create(UUID.randomUUID(), UUID.randomUUID(), NOW);
	}

	private static Stock stocked(long quantity) {
		Stock stock = stock();
		stock.entry(UUID.randomUUID(), quantity, ACTOR, NOW.plusSeconds(1));
		return stock;
	}
}
