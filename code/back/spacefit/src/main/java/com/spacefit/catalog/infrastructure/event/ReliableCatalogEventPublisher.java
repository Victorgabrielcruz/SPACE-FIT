package com.spacefit.catalog.infrastructure.event;

import com.spacefit.catalog.application.port.CatalogEventIdGenerator;
import com.spacefit.catalog.application.port.CatalogEventPublisher;
import com.spacefit.catalog.application.port.CatalogCorrelationScope;
import com.spacefit.catalog.domain.product.Product;
import com.spacefit.catalog.domain.stock.Stock;
import com.spacefit.catalog.domain.stock.StockMovement;
import com.spacefit.catalog.domain.stock.StockReservation;
import com.spacefit.catalog.event.CatalogEvent;
import com.spacefit.catalog.event.CategoryDeletedEvent;
import com.spacefit.catalog.event.CategoriesChangedEvent;
import com.spacefit.catalog.event.ProductActivatedEvent;
import com.spacefit.catalog.event.ProductActivatedPayload;
import com.spacefit.catalog.event.ProductCreatedEvent;
import com.spacefit.catalog.event.ProductCreatedPayload;
import com.spacefit.catalog.event.ProductDeactivatedEvent;
import com.spacefit.catalog.event.ProductDeactivatedPayload;
import com.spacefit.catalog.event.ProductDeletedEvent;
import com.spacefit.catalog.event.StockChangedEvent;
import com.spacefit.catalog.event.StockChangedPayload;
import com.spacefit.catalog.event.StockReleasedEvent;
import com.spacefit.catalog.event.StockReleasedPayload;
import com.spacefit.catalog.event.StockReservationItemPayload;
import com.spacefit.catalog.event.StockReservedEvent;
import com.spacefit.catalog.event.StockReservedPayload;
import com.spacefit.messaging.BusinessMessagePublisher;
import com.spacefit.shared.CorrelationContext;
import com.spacefit.shared.CurrentActor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Objects;
import java.util.UUID;

@Component
class ReliableCatalogEventPublisher implements CatalogEventPublisher {
	private static final Object FALLBACK_CORRELATION_RESOURCE =
			ReliableCatalogEventPublisher.class.getName() + ".correlationId";

	private final BusinessMessagePublisher messages;
	private final ApplicationEventPublisher springEvents;
	private final CatalogEventIdGenerator eventIds;
	private final CorrelationContext correlations;
	private final CurrentActor currentActor;
	private final CatalogCorrelationScope catalogCorrelations;

	ReliableCatalogEventPublisher(BusinessMessagePublisher messages,
			ApplicationEventPublisher springEvents, CatalogEventIdGenerator eventIds,
			CorrelationContext correlations, CurrentActor currentActor,
			CatalogCorrelationScope catalogCorrelations) {
		this.messages = messages;
		this.springEvents = springEvents;
		this.eventIds = eventIds;
		this.correlations = correlations;
		this.currentActor = currentActor;
		this.catalogCorrelations = catalogCorrelations;
	}

	@Override
	public void categoriesChanged(java.time.Instant changedAt) {
		internal(new CategoriesChangedEvent(correlationId(),
				Objects.requireNonNull(changedAt, "Category change timestamp is required")));
	}

	@Override
	public void categoryDeleted(UUID categoryId, UUID actorId, java.time.Instant deletedAt) {
		internal(new CategoryDeletedEvent(Objects.requireNonNull(categoryId, "Category id is required"),
				Objects.requireNonNull(actorId, "Actor id is required"), correlationId(),
				Objects.requireNonNull(deletedAt, "Deletion timestamp is required")));
	}

	@Override
	public void productCreated(Product product) {
		Objects.requireNonNull(product, "Product is required");
		external(ProductCreatedEvent.create(eventIds.generate(), correlationId(),
				new ProductCreatedPayload(product.id(), product.categoryId(), product.name(),
						product.brand(), product.active(), product.version(), product.createdAt())));
	}

	@Override
	public void productActivated(Product product) {
		Objects.requireNonNull(product, "Product is required");
		external(ProductActivatedEvent.create(eventIds.generate(), correlationId(),
				new ProductActivatedPayload(product.id(), product.version(), product.updatedAt(), actorId())));
	}

	@Override
	public void productDeactivated(Product product, String reason) {
		Objects.requireNonNull(product, "Product is required");
		external(ProductDeactivatedEvent.create(eventIds.generate(), correlationId(),
				new ProductDeactivatedPayload(product.id(), product.version(), product.updatedAt(),
						actorId(), reason)));
	}

	@Override
	public void productDeleted(Product product, UUID actorId) {
		Objects.requireNonNull(product, "Product is required");
		internal(new ProductDeletedEvent(product.id(), Objects.requireNonNull(actorId, "Actor id is required"),
				correlationId(), product.updatedAt()));
	}

	@Override
	public void stockChanged(Stock stock, StockMovement movement) {
		Objects.requireNonNull(stock, "Stock is required");
		Objects.requireNonNull(movement, "Stock movement is required");
		if (!stock.productVariantId().equals(movement.productVariantId())
				|| stock.quantity() != movement.newQuantity()
				|| stock.reservedQuantity() != movement.newReservedQuantity()) {
			throw new IllegalArgumentException("Movement snapshot must match the persisted stock");
		}
		external(StockChangedEvent.create(eventIds.generate(), correlationId(), stock.id(),
				new StockChangedPayload(movement.id(), movement.productVariantId(), movement.type().name(),
						movement.quantity(), movement.previousQuantity(), movement.newQuantity(),
						movement.previousReservedQuantity(), movement.newReservedQuantity(),
						stock.availableQuantity(), stock.minimumStock(), movement.referenceType(),
						movement.referenceId(), movement.createdAt())));
	}

	@Override
	public void stockReserved(StockReservation reservation) {
		Objects.requireNonNull(reservation, "Stock reservation is required");
		internal(StockReservedEvent.create(eventIds.generate(), correlationId(),
				new StockReservedPayload(reservation.id(), reservation.referenceType(),
						reservation.referenceId(), items(reservation), reservation.createdAt())));
	}

	@Override
	public void stockReleased(StockReservation reservation, String reasonCode) {
		Objects.requireNonNull(reservation, "Stock reservation is required");
		internal(StockReleasedEvent.create(eventIds.generate(), correlationId(),
				new StockReleasedPayload(reservation.id(), reservation.referenceType(),
						reservation.referenceId(), items(reservation), reservation.releasedAt(), reasonCode)));
	}

	private void external(CatalogEvent event) {
		messages.publish(event.eventId(), event.eventType(), event.version(), event.occurredAt(),
				event.correlationId(), event.aggregateId(), event.payload());
	}

	private void internal(Object event) {
		if (TransactionSynchronizationManager.isActualTransactionActive()
				&& TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
				@Override
				public void afterCommit() {
					springEvents.publishEvent(event);
				}
			});
			return;
		}
		springEvents.publishEvent(event);
	}

	private UUID correlationId() {
		var moduleCorrelation = catalogCorrelations.currentCorrelationId();
		if (moduleCorrelation.isPresent()) {
			return moduleCorrelation.get();
		}
		try {
			return correlations.correlationId();
		} catch (IllegalStateException noRequestContext) {
			if (!TransactionSynchronizationManager.isSynchronizationActive()) {
				return eventIds.generate();
			}
			Object existing = TransactionSynchronizationManager.getResource(FALLBACK_CORRELATION_RESOURCE);
			if (existing instanceof UUID correlationId) {
				return correlationId;
			}
			UUID generated = eventIds.generate();
			TransactionSynchronizationManager.bindResource(FALLBACK_CORRELATION_RESOURCE, generated);
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
				@Override
				public void afterCompletion(int status) {
					TransactionSynchronizationManager.unbindResourceIfPossible(FALLBACK_CORRELATION_RESOURCE);
				}
			});
			return generated;
		}
	}

	private UUID actorId() {
		return currentActor.find()
				.orElseThrow(() -> new IllegalStateException("Authenticated actor is required for product status events"))
				.userId();
	}

	private static java.util.List<StockReservationItemPayload> items(StockReservation reservation) {
		return reservation.items().stream().map(item ->
				new StockReservationItemPayload(item.productVariantId(), item.quantity())).toList();
	}
}
