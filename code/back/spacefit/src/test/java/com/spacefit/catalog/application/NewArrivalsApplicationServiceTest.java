package com.spacefit.catalog.application;

import com.spacefit.catalog.NewArrivalsSelectionWindow;
import com.spacefit.catalog.StorefrontProductView;
import com.spacefit.catalog.application.port.NewArrivalsRepository;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class NewArrivalsApplicationServiceTest {

	private static final Instant NOW = Instant.parse("2026-09-08T15:00:00Z");

	@Test
	void selectsSevenDayWindowWithoutExpandingToFillTheLimit() {
		NewArrivalsRepository repository = mock(NewArrivalsRepository.class);
		List<StorefrontProductView> twoProducts = List.of(product(1), product(2));
		when(repository.findSellableProducts(NOW.minusSeconds(7 * 86_400L), NOW, 8))
				.thenReturn(twoProducts);

		var result = new NewArrivalsApplicationService(repository).getNewArrivals(8, NOW);

		assertEquals(NewArrivalsSelectionWindow.LAST_7_DAYS, result.selectionWindow());
		assertEquals("Lançamentos da Semana", result.title());
		assertEquals(twoProducts, result.products());
		verify(repository).findSellableProducts(NOW.minusSeconds(7 * 86_400L), NOW, 8);
		verifyNoMoreInteractions(repository);
	}

	@Test
	void fallsBackToThirtyDaysOnlyAfterSevenDaysIsEmpty() {
		NewArrivalsRepository repository = mock(NewArrivalsRepository.class);
		when(repository.findSellableProducts(NOW.minusSeconds(7 * 86_400L), NOW, 8)).thenReturn(List.of());
		when(repository.findSellableProducts(NOW.minusSeconds(30 * 86_400L), NOW, 8))
				.thenReturn(List.of(product(1)));

		var result = new NewArrivalsApplicationService(repository).getNewArrivals(8, NOW);

		assertEquals(NewArrivalsSelectionWindow.LAST_30_DAYS, result.selectionWindow());
		assertEquals("Últimos Lançamentos", result.title());
		InOrder order = inOrder(repository);
		order.verify(repository).findSellableProducts(NOW.minusSeconds(7 * 86_400L), NOW, 8);
		order.verify(repository).findSellableProducts(NOW.minusSeconds(30 * 86_400L), NOW, 8);
		verify(repository, never()).findSellableProducts(NOW.minusSeconds(90 * 86_400L), NOW, 8);
	}

	@Test
	void fallsBackToNinetyDaysOnlyAfterEarlierWindowsAreEmpty() {
		NewArrivalsRepository repository = mock(NewArrivalsRepository.class);
		when(repository.findSellableProducts(NOW.minusSeconds(90 * 86_400L), NOW, 8))
				.thenReturn(List.of(product(1)));

		var result = new NewArrivalsApplicationService(repository).getNewArrivals(8, NOW);

		assertEquals(NewArrivalsSelectionWindow.LAST_90_DAYS, result.selectionWindow());
		InOrder order = inOrder(repository);
		order.verify(repository).findSellableProducts(NOW.minusSeconds(7 * 86_400L), NOW, 8);
		order.verify(repository).findSellableProducts(NOW.minusSeconds(30 * 86_400L), NOW, 8);
		order.verify(repository).findSellableProducts(NOW.minusSeconds(90 * 86_400L), NOW, 8);
		verify(repository, never()).findSellableProducts(null, NOW, 8);
	}

	@Test
	void fallsBackToLatestAndCanReturnAnEmptyCatalog() {
		NewArrivalsRepository repository = mock(NewArrivalsRepository.class);
		NewArrivalsApplicationService service = new NewArrivalsApplicationService(repository);

		var empty = service.getNewArrivals(8, NOW);

		assertEquals(NewArrivalsSelectionWindow.LATEST, empty.selectionWindow());
		assertEquals("Últimos Lançamentos", empty.title());
		assertEquals(List.of(), empty.products());
		verify(repository).findSellableProducts(null, NOW, 8);
	}

	@Test
	void rejectsLimitsOutsideThePublicContract() {
		NewArrivalsApplicationService service = new NewArrivalsApplicationService(mock(NewArrivalsRepository.class));

		assertThrows(IllegalArgumentException.class, () -> service.getNewArrivals(0, NOW));
		assertThrows(IllegalArgumentException.class, () -> service.getNewArrivals(-1, NOW));
		assertThrows(IllegalArgumentException.class, () -> service.getNewArrivals(25, NOW));
	}

	private static StorefrontProductView product(int suffix) {
		return new StorefrontProductView(new UUID(0, suffix), UUID.randomUUID(), "Produto " + suffix,
				null, null, new BigDecimal("100.00"), null, false, List.of(), List.of(), List.of());
	}
}
