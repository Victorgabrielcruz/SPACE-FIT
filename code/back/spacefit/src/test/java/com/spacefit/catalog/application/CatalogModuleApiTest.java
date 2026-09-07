package com.spacefit.catalog.application;

import com.spacefit.catalog.CatalogItemRequest;
import com.spacefit.catalog.CatalogProductSnapshot;
import com.spacefit.catalog.CatalogQueryApi;
import com.spacefit.catalog.CatalogQuote;
import com.spacefit.catalog.CatalogReservationResult;
import com.spacefit.catalog.CatalogSalesItem;
import com.spacefit.catalog.CatalogVariantSnapshot;
import com.spacefit.catalog.application.model.ProductView;
import com.spacefit.catalog.application.model.QuoteView;
import com.spacefit.catalog.application.model.ReservationView;
import com.spacefit.catalog.application.model.SalesItemView;
import com.spacefit.catalog.application.model.StockItemInput;
import com.spacefit.catalog.application.model.VariantView;
import com.spacefit.catalog.application.port.CatalogCorrelationScope;
import com.spacefit.catalog.domain.stock.StockReservationStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CatalogModuleApiTest {

	@Test
	void queryBoundaryMapsBatchQuotesWithoutExposingCost() {
		CatalogQueryService queries = mock(CatalogQueryService.class);
		UUID variantId = UUID.randomUUID();
		when(queries.quoteVariants(any())).thenReturn(List.of(new QuoteView(UUID.randomUUID(), variantId,
				"Camiseta", "CAM-01", "https://cdn.example/item.jpg",
				new BigDecimal("79.90"), new BigDecimal("30.00"), 2, 5, true)));
		CatalogQueryApi api = api(queries, mock(StockReservationApplicationService.class), scope());

		List<CatalogQuote> result = api.quoteVariants(List.of(new CatalogItemRequest(variantId, 2)));

		assertEquals(new BigDecimal("79.90"), result.getFirst().unitPrice());
		assertEquals("https://cdn.example/item.jpg", result.getFirst().imageUrl());
		assertFalse(hasComponent(CatalogQuote.class, "unitCost"));
		assertFalse(hasComponent(CatalogProductSnapshot.class, "cost"));
		assertFalse(hasComponent(CatalogVariantSnapshot.class, "cost"));
	}

	@Test
	void inventoryBoundaryRequiresActorAndCorrelationAndPreservesTheScope() {
		StockReservationApplicationService inventory = mock(StockReservationApplicationService.class);
		CatalogCorrelationScope correlations = scope();
		UUID referenceId = UUID.randomUUID();
		UUID actorId = UUID.randomUUID();
		UUID correlationId = UUID.randomUUID();
		UUID variantId = UUID.randomUUID();
		when(inventory.reserve(any())).thenReturn(new ReservationView(UUID.randomUUID(), "ORDER", referenceId,
				StockReservationStatus.RESERVED, Instant.now(), null, null,
				List.of(new StockItemInput(variantId, 1))));
		CatalogModuleApi api = api(mock(CatalogQueryService.class), inventory, correlations);

		CatalogReservationResult result = api.reserve("order", referenceId,
				List.of(new CatalogItemRequest(variantId, 1)), actorId, correlationId);

		assertEquals("RESERVED", result.status());
		verify(correlations).withCorrelation(eq(correlationId), any());
		verify(inventory).reserve(org.mockito.ArgumentMatchers.argThat(command ->
				command.actorId().equals(actorId) && command.referenceId().equals(referenceId)));
		assertThrows(NullPointerException.class, () -> api.reserve("ORDER", referenceId,
				List.of(new CatalogItemRequest(variantId, 1)), null, correlationId));
	}

	@Test
	void salesBoundaryAloneReceivesCost() {
		CatalogQueryService queries = mock(CatalogQueryService.class);
		UUID variantId = UUID.randomUUID();
		when(queries.quoteForSales(any())).thenReturn(List.of(new SalesItemView(UUID.randomUUID(), variantId,
				"Camiseta", "CAM-01", "Preto", "M", new BigDecimal("80.00"),
				new BigDecimal("30.00"), 4, true)));
		CatalogModuleApi api = api(queries, mock(StockReservationApplicationService.class), scope());

		List<CatalogSalesItem> result = api.quoteForSale(List.of(new CatalogItemRequest(variantId, 1)));

		assertEquals(new BigDecimal("30.00"), result.getFirst().unitCost());
	}

	private static CatalogModuleApi api(CatalogQueryService queries,
			StockReservationApplicationService inventory, CatalogCorrelationScope correlations) {
		return new CatalogModuleApi(queries, inventory, correlations);
	}

	@SuppressWarnings("unchecked")
	private static CatalogCorrelationScope scope() {
		CatalogCorrelationScope scope = mock(CatalogCorrelationScope.class);
		when(scope.withCorrelation(any(), any())).thenAnswer(invocation ->
				((Supplier<Object>) invocation.getArgument(1)).get());
		return scope;
	}

	private static boolean hasComponent(Class<?> type, String name) {
		return java.util.Arrays.stream(type.getRecordComponents()).anyMatch(component -> component.getName().equals(name));
	}
}
