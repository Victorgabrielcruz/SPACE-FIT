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

/**
 * Implementação do port {@link CatalogEventPublisher} responsável pela publicação
 * confiável dos eventos de domínio do catálogo.
 *
 * <p>Eventos considerados externos (destinados a outros bounded contexts, como
 * {@code ProductCreated}, {@code ProductActivated}, {@code ProductDeactivated} e
 * {@code StockChanged}) são publicados através de {@link BusinessMessagePublisher},
 * que garante entrega confiável via padrão outbox (persistência transacional da
 * mensagem seguida de envio assíncrono com nova tentativa em caso de falha).
 * Eventos internos ao módulo (ex: {@code StockReserved}, {@code StockReleased},
 * {@code ProductDeleted}, {@code CategoryDeleted}, {@code CategoriesChanged}) são
 * publicados via {@link ApplicationEventPublisher} do Spring, sendo adiados até o
 * commit da transação corrente quando houver uma transação ativa, evitando que
 * consumidores reajam a mudanças que podem ainda ser desfeitas por rollback.</p>
 */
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

	/**
	 * @param messages publicador confiável de mensagens externas
	 * @param springEvents publicador de eventos internos do Spring
	 * @param eventIds gerador de identificadores de evento
	 * @param correlations resolvedor de correlação da requisição
	 * @param catalogCorrelations escopo de correlação das chamadas entre módulos
	 * @param security contexto que fornece o ator autenticado
	 */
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

	/**
	 * Publica o evento interno de mudança de categorias.
	 *
	 * @param changedAt instante em que a mudança de categoria foi confirmada
	 */
	@Override
	public void categoriesChanged(java.time.Instant changedAt) {
		internal(new CategoriesChangedEvent(correlationId(),
				Objects.requireNonNull(changedAt, "Category change timestamp is required")));
	}

	/**
	 * Publica o evento interno de exclusão de categoria.
	 *
	 * @param categoryId identificador da categoria excluída
	 * @param actorId identificador do usuário responsável pela exclusão
	 * @param deletedAt instante em que a exclusão foi confirmada
	 */
	@Override
	public void categoryDeleted(UUID categoryId, UUID actorId, java.time.Instant deletedAt) {
		internal(new CategoryDeletedEvent(Objects.requireNonNull(categoryId, "Category id is required"),
				Objects.requireNonNull(actorId, "Actor id is required"), correlationId(),
				Objects.requireNonNull(deletedAt, "Deletion timestamp is required")));
	}

	/**
	 * Publica de forma confiável o evento externo de criação de produto.
	 *
	 * @param product produto recém-criado
	 */
	@Override
	public void productCreated(Product product) {
		Objects.requireNonNull(product, "Product is required");
		external(ProductCreatedEvent.create(eventIds.generate(), correlationId(),
				new ProductCreatedPayload(product.id(), product.categoryId(), product.name(),
						product.brand(), product.active(), product.version(), product.createdAt())));
	}

	/**
	 * Publica de forma confiável o evento externo de ativação de produto.
	 *
	 * @param product produto ativado
	 */
	@Override
	public void productActivated(Product product) {
		Objects.requireNonNull(product, "Product is required");
		external(ProductActivatedEvent.create(eventIds.generate(), correlationId(),
				new ProductActivatedPayload(product.id(), product.version(), product.updatedAt(), actorId())));
	}

	/**
	 * Publica de forma confiável o evento externo de desativação de produto.
	 *
	 * @param product produto desativado
	 * @param reason motivo da desativação, opcional
	 */
	@Override
	public void productDeactivated(Product product, String reason) {
		Objects.requireNonNull(product, "Product is required");
		external(ProductDeactivatedEvent.create(eventIds.generate(), correlationId(),
				new ProductDeactivatedPayload(product.id(), product.version(), product.updatedAt(),
						actorId(), reason)));
	}

	/**
	 * Publica o evento interno de exclusão de produto.
	 *
	 * @param product produto excluído
	 * @param actorId identificador do usuário responsável pela exclusão
	 */
	@Override
	public void productDeleted(Product product, UUID actorId) {
		Objects.requireNonNull(product, "Product is required");
		internal(new ProductDeletedEvent(product.id(), Objects.requireNonNull(actorId, "Actor id is required"),
				correlationId(), product.updatedAt()));
	}

	/**
	 * Publica de forma confiável o evento externo de mudança de estoque, validando que
	 * a movimentação informada é consistente com o estado atual do estoque.
	 *
	 * @param stock estado atual do estoque após a movimentação
	 * @param movement movimentação de estoque confirmada
	 * @throws IllegalArgumentException se a movimentação não corresponder ao estoque persistido
	 */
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

	/**
	 * Publica o evento interno de reserva de estoque.
	 *
	 * @param reservation reserva de estoque criada
	 */
	@Override
	public void stockReserved(StockReservation reservation) {
		Objects.requireNonNull(reservation, "Stock reservation is required");
		internal(StockReservedEvent.create(eventIds.generate(), correlationId(),
				new StockReservedPayload(reservation.id(), reservation.referenceType(),
						reservation.referenceId(), items(reservation), reservation.createdAt())));
	}

	/**
	 * Publica o evento interno de liberação de estoque.
	 *
	 * @param reservation reserva de estoque liberada
	 * @param reasonCode código do motivo da liberação
	 */
	@Override
	public void stockReleased(StockReservation reservation, String reasonCode) {
		Objects.requireNonNull(reservation, "Stock reservation is required");
		internal(StockReleasedEvent.create(eventIds.generate(), correlationId(),
				new StockReleasedPayload(reservation.id(), reservation.referenceType(),
						reservation.referenceId(), items(reservation), reservation.releasedAt(), reasonCode)));
	}

	/**
	 * Publica um evento externo através do outbox transacional, garantindo entrega
	 * confiável para consumidores fora do módulo.
	 *
	 * @param event evento externo a publicar
	 */
	private void external(CatalogEvent event) {
		messages.publish(event.eventId(), event.eventType(), event.version(), event.occurredAt(),
				event.correlationId(), event.aggregateId(), event.payload());
	}

	/**
	 * Publica um evento interno via {@link ApplicationEventPublisher}, adiando a
	 * publicação até o commit da transação corrente quando houver uma transação ativa.
	 *
	 * @param event evento interno a publicar
	 */
	private void internal(Object event) {
		if (TransactionSynchronizationManager.isActualTransactionActive()
				&& TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
				/** {@inheritDoc} */
				@Override
				public void afterCommit() {
					springEvents.publishEvent(event);
				}
			});
			return;
		}
		springEvents.publishEvent(event);
	}

	/**
	 * Resolve o identificador de correlação a ser usado no evento, priorizando o
	 * escopo de correlação do próprio módulo, em seguida o contexto de correlação
	 * da requisição corrente e, por fim, um identificador gerado e vinculado à
	 * transação corrente, garantindo que a mesma correlação seja reaproveitada em
	 * publicações subsequentes dentro da mesma transação.
	 *
	 * @return identificador de correlação a ser usado no evento
	 */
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
				/** {@inheritDoc} */
				@Override
				public void afterCompletion(int status) {
					TransactionSynchronizationManager.unbindResourceIfPossible(FALLBACK_CORRELATION_RESOURCE);
				}
			});
			return generated;
		}
	}

	/**
	 * Resolve o identificador do usuário autenticado atual, exigido para os eventos
	 * de mudança de status de produto.
	 *
	 * @return identificador do ator autenticado atual
	 * @throws IllegalStateException se não houver ator autenticado no contexto atual
	 */
	private UUID actorId() {
		return currentActor.find()
				.orElseThrow(() -> new IllegalStateException("Authenticated actor is required for product status events"))
				.userId();
	}

	/**
	 * Converte os itens de uma reserva de estoque para os payloads públicos usados
	 * nos eventos de reserva e liberação.
	 *
	 * @param reservation reserva de estoque de origem
	 * @return lista de itens de reserva no formato de payload público
	 */
	private static java.util.List<StockReservationItemPayload> items(StockReservation reservation) {
		return reservation.items().stream().map(item ->
				new StockReservationItemPayload(item.productVariantId(), item.quantity())).toList();
	}
}
