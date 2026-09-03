package com.spacefit.catalog.infrastructure.event;

import com.spacefit.catalog.application.port.CatalogEventIdGenerator;
import com.spacefit.catalog.application.port.CatalogCorrelationScope;
import com.spacefit.catalog.domain.category.Category;
import com.spacefit.catalog.domain.product.Product;
import com.spacefit.catalog.domain.product.ProductVariant;
import com.spacefit.catalog.domain.stock.Stock;
import com.spacefit.catalog.domain.stock.StockReference;
import com.spacefit.catalog.domain.stock.StockReservation;
import com.spacefit.catalog.domain.stock.StockReservationItem;
import com.spacefit.catalog.event.StockReleasedEvent;
import com.spacefit.catalog.event.StockReservedEvent;
import com.spacefit.messaging.BusinessMessagePublisher;
import com.spacefit.shared.CorrelationContext;
import com.spacefit.shared.CurrentActor;
import com.spacefit.shared.CurrentActorView;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReliableCatalogEventPublisherTest {

	private static final Instant NOW = Instant.parse("2026-09-03T12:00:00Z");

	@AfterEach
	void clearTransactionState() {
		if (TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.clearSynchronization();
		}
		TransactionSynchronizationManager.setActualTransactionActive(false);
	}

	@Test
	void externalizesProductAndStockEventsWithOwnedEnvelopeMetadata() {
		Fixtures fixtures = new Fixtures();
		Product product = product();
		Stock stock = Stock.create(UUID.randomUUID(), product.variants().getFirst().id(), NOW);
		var movement = stock.entry(UUID.randomUUID(), 5, fixtures.actorId, NOW.plusSeconds(1));

		fixtures.publisher.productCreated(product);
		fixtures.publisher.productActivated(product);
		fixtures.publisher.productDeactivated(product, "ADMIN_REQUEST");
		fixtures.publisher.stockChanged(stock, movement);

		verify(fixtures.messages).publish(any(UUID.class), eq("ProductCreated"), eq(1),
				eq(product.createdAt()), eq(fixtures.correlationId), eq(product.id()), any());
		verify(fixtures.messages).publish(any(UUID.class), eq("ProductActivated"), eq(1),
				eq(product.updatedAt()), eq(fixtures.correlationId), eq(product.id()), any());
		verify(fixtures.messages).publish(any(UUID.class), eq("ProductDeactivated"), eq(1),
				eq(product.updatedAt()), eq(fixtures.correlationId), eq(product.id()), any());
		verify(fixtures.messages).publish(any(UUID.class), eq("StockChanged"), eq(1),
				eq(movement.createdAt()), eq(fixtures.correlationId), eq(stock.id()), any());
	}

	@Test
	void publishesInternalReservationEventsOnlyAfterCommit() {
		Fixtures fixtures = new Fixtures();
		StockReservation reservation = reservation();
		TransactionSynchronizationManager.setActualTransactionActive(true);
		TransactionSynchronizationManager.initSynchronization();

		fixtures.publisher.stockReserved(reservation);

		verify(fixtures.springEvents, never()).publishEvent(any());
		TransactionSynchronizationManager.getSynchronizations()
				.forEach(TransactionSynchronization::afterCommit);
		ArgumentCaptor<Object> event = ArgumentCaptor.forClass(Object.class);
		verify(fixtures.springEvents).publishEvent(event.capture());
		assertEquals(StockReservedEvent.class, event.getValue().getClass());
	}

	@Test
	void doesNotPublishInternalEventWhenTransactionRollsBack() {
		Fixtures fixtures = new Fixtures();
		StockReservation reservation = reservation();
		reservation.release(NOW.plusSeconds(1));
		TransactionSynchronizationManager.setActualTransactionActive(true);
		TransactionSynchronizationManager.initSynchronization();

		fixtures.publisher.stockReleased(reservation, "ORDER_CANCELLED");
		TransactionSynchronizationManager.getSynchronizations().forEach(synchronization ->
				synchronization.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));

		verify(fixtures.springEvents, never()).publishEvent(any(StockReleasedEvent.class));
	}

	@Test
	void prefersCorrelationFromSynchronousModuleInvocation() {
		Fixtures fixtures = new Fixtures();
		UUID moduleCorrelation = UUID.randomUUID();
		when(fixtures.catalogCorrelations.currentCorrelationId()).thenReturn(Optional.of(moduleCorrelation));
		Product product = product();

		fixtures.publisher.productCreated(product);

		verify(fixtures.messages).publish(any(UUID.class), eq("ProductCreated"), eq(1),
				eq(product.createdAt()), eq(moduleCorrelation), eq(product.id()), any());
	}

	private static Product product() {
		Category category = Category.create(UUID.randomUUID(), "Roupas", null, null, List.of(), NOW);
		UUID productId = UUID.randomUUID();
		return Product.create(productId, category, "Camiseta", null, "Space Fit",
				new BigDecimal("99.90"), null, List.of(ProductVariant.create(UUID.randomUUID(),
						productId, "CAM-01", "Preto", "M", null, BigDecimal.TEN, null)), NOW);
	}

	private static StockReservation reservation() {
		return StockReservation.create(UUID.randomUUID(), new StockReference("ORDER", UUID.randomUUID()),
				List.of(new StockReservationItem(UUID.randomUUID(), 2)), NOW);
	}

	private static final class Fixtures {
		final BusinessMessagePublisher messages = mock(BusinessMessagePublisher.class);
		final ApplicationEventPublisher springEvents = mock(ApplicationEventPublisher.class);
		final CatalogEventIdGenerator eventIds = UUID::randomUUID;
		final CorrelationContext correlations = mock(CorrelationContext.class);
		final CurrentActor currentActor = mock(CurrentActor.class);
		final CatalogCorrelationScope catalogCorrelations = mock(CatalogCorrelationScope.class);
		final UUID correlationId = UUID.randomUUID();
		final UUID actorId = UUID.randomUUID();
		final ReliableCatalogEventPublisher publisher;

		Fixtures() {
			when(correlations.correlationId()).thenReturn(correlationId);
			when(currentActor.find()).thenReturn(Optional.of(new CurrentActorView(actorId, Set.of())));
			publisher = new ReliableCatalogEventPublisher(messages, springEvents, eventIds,
					correlations, currentActor, catalogCorrelations);
		}
	}
}
