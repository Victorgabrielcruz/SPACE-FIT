package com.spacefit.catalog.application;

import com.spacefit.catalog.application.model.MovementView;
import com.spacefit.catalog.application.model.ReservationCommand;
import com.spacefit.catalog.application.model.ReservationView;
import com.spacefit.catalog.application.model.StockItemInput;
import com.spacefit.catalog.application.port.CatalogIdGenerator;
import com.spacefit.catalog.application.port.CatalogEventPublisher;
import com.spacefit.catalog.application.port.StockMovementRepository;
import com.spacefit.catalog.application.port.StockRepository;
import com.spacefit.catalog.application.port.StockReservationRepository;
import com.spacefit.catalog.domain.DomainValidationException;
import com.spacefit.catalog.domain.stock.InsufficientStockException;
import com.spacefit.catalog.domain.stock.ReservationConflictException;
import com.spacefit.catalog.domain.stock.Stock;
import com.spacefit.catalog.domain.stock.StockMovement;
import com.spacefit.catalog.domain.stock.StockMovementType;
import com.spacefit.catalog.domain.stock.StockReference;
import com.spacefit.catalog.domain.stock.StockReservation;
import com.spacefit.catalog.domain.stock.StockReservationItem;
import com.spacefit.catalog.domain.stock.StockReservationStatus;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Serviço de aplicação responsável pelo ciclo de vida de reservas de estoque
 * (reservar/consumir/liberar) e pelo consumo direto de estoque em vendas de balcão do módulo
 * {@code catalog}. Coordena os ports {@link StockReservationRepository} (persistência das
 * reservas), {@link StockRepository} (bloqueio pessimista e persistência de estoque),
 * {@link StockMovementRepository} (persistência e idempotência dos movimentos),
 * {@link CatalogIdGenerator} e {@link CatalogEventPublisher}. Para evitar deadlocks quando
 * múltiplas variantes são bloqueadas simultaneamente, os estoques são sempre bloqueados em
 * ordem determinística pelo UUID da variante (ordenação lexicográfica). Cada operação é
 * executada em uma única transação, garantindo comportamento "tudo ou nada" (all-or-nothing)
 * entre todos os itens envolvidos, e é idempotente por referência externa (ex.: tipo/id do
 * pedido), de modo que reenvios da mesma operação retornam o resultado já persistido em vez de
 * duplicá-lo.
 */
public class StockReservationApplicationService {

	private final StockReservationRepository reservations;
	private final StockRepository stocks;
	private final StockMovementRepository movements;
	private final CatalogIdGenerator ids;
	private final CatalogEventPublisher events;
	private final Clock clock;

	/**
	 * @param reservations repositório de reservas
	 * @param stocks repositório de saldos de estoque
	 * @param movements repositório do histórico de movimentações
	 * @param ids gerador de identificadores do catálogo
	 * @param events publicador de eventos do catálogo
	 * @param clock relógio usado para registrar instantes consistentes
	 */
	public StockReservationApplicationService(StockReservationRepository reservations,
			StockRepository stocks, StockMovementRepository movements,
			CatalogIdGenerator ids, CatalogEventPublisher events, Clock clock) {
		this.reservations = reservations;
		this.stocks = stocks;
		this.movements = movements;
		this.ids = ids;
		this.events = events;
		this.clock = clock;
	}

	/**
	 * Reserva estoque para os itens solicitados associados a uma referência externa (ex.:
	 * pedido), de forma idempotente: se já existir uma reserva para a mesma referência, esta é
	 * retornada após validar que os itens são compatíveis, em vez de reservar novamente.
	 * Executado em uma única transação com bloqueio pessimista ordenado dos estoques
	 * envolvidos, garantindo que a reserva de todas as variantes seja atômica ("tudo ou nada").
	 *
	 * @param command comando com a referência externa, os itens e o ator da reserva
	 * @return a visão da reserva criada ou já existente
	 * @throws com.spacefit.catalog.domain.stock.InsufficientStockException se algum item não
	 *         tiver quantidade disponível suficiente
	 * @throws CatalogResourceNotFoundException se alguma variante solicitada não possuir
	 *         estoque
	 * @throws com.spacefit.catalog.domain.DomainValidationException se a coleção de itens for
	 *         inválida
	 */
	@Transactional
	public ReservationView reserve(ReservationCommand command) {
		Objects.requireNonNull(command, "Reservation command is required");
		StockReference reference = new StockReference(command.referenceType(), command.referenceId());
		List<StockReservationItem> requestedItems = items(command.items());
		var existing = reservations.findByReferenceForUpdate(reference);
		if (existing.isPresent()) {
			existing.get().requireCompatible(requestedItems);
			return ReservationView.from(existing.get());
		}
		Instant now = clock.instant();
		StockReservation reservation = StockReservation.create(ids.generate(), reference, requestedItems, now);
		Map<UUID, Stock> lockedStocks = lockStocks(reservation.items());
		requireAvailable(lockedStocks, reservation.items());
		List<StockMovement> createdMovements = new ArrayList<>();
		for (StockReservationItem item : reservation.items()) {
			createdMovements.add(lockedStocks.get(item.productVariantId()).reserve(
					ids.generate(), item.quantity(), reference, command.actorId(), now));
		}
		stocks.saveAll(lockedStocks.values());
		movements.saveAll(createdMovements);
		StockReservation saved = reservations.save(reservation);
		publishStockChanges(lockedStocks, createdMovements);
		events.stockReserved(saved);
		return ReservationView.from(saved);
	}

	/**
	 * Consome (efetiva) uma reserva de estoque existente para a referência externa informada,
	 * convertendo a quantidade reservada em saída definitiva de estoque. Idempotente: se a
	 * reserva já estiver consumida, apenas retorna seu estado atual. Executado em uma única
	 * transação com bloqueio pessimista ordenado dos estoques envolvidos, garantindo
	 * atomicidade "tudo ou nada" entre todos os itens da reserva.
	 *
	 * @param referenceType tipo da referência externa associada à reserva
	 * @param referenceId identificador da referência externa associada à reserva
	 * @param actorId identificador do ator responsável pela operação
	 * @return a visão da reserva consumida
	 * @throws CatalogResourceNotFoundException se a reserva não existir
	 * @throws com.spacefit.catalog.domain.DomainValidationException se o estoque não mais
	 *         corresponder à quantidade reservada
	 */
	@Transactional
	public ReservationView consume(String referenceType, UUID referenceId, UUID actorId) {
		StockReference reference = new StockReference(referenceType, referenceId);
		StockReservation reservation = reservationForUpdate(reference);
		if (reservation.status() == StockReservationStatus.CONSUMED) {
			return ReservationView.from(reservation);
		}
		if (reservation.status() == StockReservationStatus.RELEASED) {
			reservation.consume(clock.instant());
		}
		Instant now = clock.instant();
		Map<UUID, Stock> lockedStocks = lockStocks(reservation.items());
		requireReserved(lockedStocks, reservation.items());
		List<StockMovement> createdMovements = new ArrayList<>();
		for (StockReservationItem item : reservation.items()) {
			createdMovements.add(lockedStocks.get(item.productVariantId()).consumeReservation(
					ids.generate(), item.quantity(), reference, actorId, now));
		}
		reservation.consume(now);
		stocks.saveAll(lockedStocks.values());
		movements.saveAll(createdMovements);
		StockReservation saved = reservations.save(reservation);
		publishStockChanges(lockedStocks, createdMovements);
		return ReservationView.from(saved);
	}

	/**
	 * Libera uma reserva de estoque existente para a referência externa informada, devolvendo
	 * a quantidade reservada ao estoque disponível. Idempotente: se a reserva já estiver
	 * liberada, apenas retorna seu estado atual. Executado em uma única transação com bloqueio
	 * pessimista ordenado dos estoques envolvidos, garantindo atomicidade "tudo ou nada" entre
	 * todos os itens da reserva.
	 *
	 * @param referenceType tipo da referência externa associada à reserva
	 * @param referenceId identificador da referência externa associada à reserva
	 * @param actorId identificador do ator responsável pela operação
	 * @return a visão da reserva liberada
	 * @throws CatalogResourceNotFoundException se a reserva não existir
	 * @throws com.spacefit.catalog.domain.DomainValidationException se o estoque não mais
	 *         corresponder à quantidade reservada
	 */
	@Transactional
	public ReservationView release(String referenceType, UUID referenceId, UUID actorId) {
		StockReference reference = new StockReference(referenceType, referenceId);
		StockReservation reservation = reservationForUpdate(reference);
		if (reservation.status() == StockReservationStatus.RELEASED) {
			return ReservationView.from(reservation);
		}
		if (reservation.status() == StockReservationStatus.CONSUMED) {
			reservation.release(clock.instant());
		}
		Instant now = clock.instant();
		Map<UUID, Stock> lockedStocks = lockStocks(reservation.items());
		requireReserved(lockedStocks, reservation.items());
		List<StockMovement> createdMovements = new ArrayList<>();
		for (StockReservationItem item : reservation.items()) {
			createdMovements.add(lockedStocks.get(item.productVariantId()).releaseReservation(
					ids.generate(), item.quantity(), reference, actorId, now));
		}
		reservation.release(now);
		stocks.saveAll(lockedStocks.values());
		movements.saveAll(createdMovements);
		StockReservation saved = reservations.save(reservation);
		publishStockChanges(lockedStocks, createdMovements);
		events.stockReleased(saved, "REQUESTED");
		return ReservationView.from(saved);
	}

	/**
	 * Consome estoque diretamente (sem reserva prévia) para uma venda de balcão (contra
	 * recibo), de forma idempotente por identificador de venda: reenvios com o mesmo
	 * {@code saleId} e os mesmos itens retornam os movimentos já registrados. Executado em uma
	 * única transação com bloqueio pessimista ordenado dos estoques envolvidos, garantindo
	 * atomicidade "tudo ou nada" entre todos os itens da venda.
	 *
	 * @param saleId identificador da venda de balcão
	 * @param requestedItems itens (variante + quantidade) consumidos
	 * @param actorId identificador do ator responsável pela operação
	 * @return lista de visões dos movimentos de estoque gerados (ou já existentes)
	 * @throws com.spacefit.catalog.domain.stock.InsufficientStockException se algum item não
	 *         tiver quantidade disponível suficiente
	 * @throws com.spacefit.catalog.domain.stock.ReservationConflictException se o
	 *         {@code saleId} já tiver sido usado com um conjunto de itens diferente
	 * @throws CatalogResourceNotFoundException se alguma variante solicitada não possuir
	 *         estoque
	 */
	@Transactional
	public List<MovementView> consumeCounterSale(UUID saleId,
			Collection<StockItemInput> requestedItems, UUID actorId) {
		StockReference reference = new StockReference("COUNTER_SALE", saleId);
		List<StockReservationItem> normalizedItems = normalizeItems(requestedItems);
		List<StockMovement> existing = movements.findByReference(reference);
		if (!existing.isEmpty()) {
			requireSameCounterSaleItems(existing, normalizedItems);
			return existing.stream().map(MovementView::from).toList();
		}
		Instant now = clock.instant();
		Map<UUID, Stock> lockedStocks = lockStocks(normalizedItems);
		existing = movements.findByReference(reference);
		if (!existing.isEmpty()) {
			requireSameCounterSaleItems(existing, normalizedItems);
			return existing.stream().map(MovementView::from).toList();
		}
		requireAvailable(lockedStocks, normalizedItems);
		List<StockMovement> createdMovements = new ArrayList<>();
		for (StockReservationItem item : normalizedItems) {
			createdMovements.add(lockedStocks.get(item.productVariantId()).consumeCounterSale(
					ids.generate(), item.quantity(), reference, actorId, now));
		}
		stocks.saveAll(lockedStocks.values());
		movements.saveAll(createdMovements);
		publishStockChanges(lockedStocks, createdMovements);
		return createdMovements.stream().map(MovementView::from).toList();
	}

	/** Publica o evento de mudança de estoque para cada movimento criado. */
	private void publishStockChanges(Map<UUID, Stock> stocksByVariant,
			Collection<StockMovement> createdMovements) {
		createdMovements.forEach(movement ->
				events.stockChanged(stocksByVariant.get(movement.productVariantId()), movement));
	}

	/** Valida que os movimentos de venda de balcão já existentes correspondem ao conjunto de itens solicitado. */
	private static void requireSameCounterSaleItems(List<StockMovement> existing,
			List<StockReservationItem> requested) {
		Map<UUID, Long> existingItems = new LinkedHashMap<>();
		for (StockMovement movement : existing) {
			if (movement.type() != StockMovementType.COUNTER_SALE) {
				throw new ReservationConflictException(
						"Counter sale reference is already used by another operation");
			}
			existingItems.put(movement.productVariantId(), movement.quantity());
		}
		Map<UUID, Long> requestedMap = new LinkedHashMap<>();
		requested.forEach(item -> requestedMap.put(item.productVariantId(), item.quantity()));
		if (!existingItems.equals(requestedMap)) {
			throw new ReservationConflictException(
					"Counter sale retry contains a different item set");
		}
	}

	/** Busca, com bloqueio pessimista para atualização, a reserva associada à referência informada. */
	private StockReservation reservationForUpdate(StockReference reference) {
		return reservations.findByReferenceForUpdate(reference)
				.orElseThrow(() -> new CatalogResourceNotFoundException("Stock reservation", reference.id()));
	}

	/** Bloqueia (pessimista) os estoques das variantes envolvidas, em ordem determinística pelo UUID, evitando deadlocks. */
	private Map<UUID, Stock> lockStocks(Collection<StockReservationItem> items) {
		List<UUID> orderedIds = items.stream().map(StockReservationItem::productVariantId)
				.distinct().sorted(Comparator.comparing(UUID::toString)).toList();
		List<Stock> found = stocks.findByVariantIdsForUpdate(orderedIds);
		Map<UUID, Stock> byVariant = new LinkedHashMap<>();
		found.forEach(stock -> byVariant.put(stock.productVariantId(), stock));
		for (UUID variantId : orderedIds) {
			if (!byVariant.containsKey(variantId)) {
				throw new CatalogResourceNotFoundException("Stock for variant", variantId);
			}
		}
		return byVariant;
	}

	/** Verifica que cada item possui quantidade disponível suficiente no estoque bloqueado. */
	private static void requireAvailable(Map<UUID, Stock> stocks,
			Collection<StockReservationItem> items) {
		for (StockReservationItem item : items) {
			if (stocks.get(item.productVariantId()).availableQuantity() < item.quantity()) {
				throw new InsufficientStockException();
			}
		}
	}

	/** Verifica que cada item ainda possui quantidade reservada suficiente no estoque bloqueado. */
	private static void requireReserved(Map<UUID, Stock> stocks,
			Collection<StockReservationItem> items) {
		for (StockReservationItem item : items) {
			if (stocks.get(item.productVariantId()).reservedQuantity() < item.quantity()) {
				throw new DomainValidationException("Reservation stock no longer matches its item set");
			}
		}
	}

	/** Converte os itens de entrada para itens de reserva normalizados (agregados e validados). */
	private static List<StockReservationItem> items(Collection<StockItemInput> source) {
		return normalizeItems(source);
	}

	/** Converte, valida e agrega (por variante) a coleção de itens de estoque informada. */
	private static List<StockReservationItem> normalizeItems(Collection<StockItemInput> source) {
		if (source == null || source.isEmpty()) {
			throw new DomainValidationException("Stock operation requires at least one item");
		}
		List<StockReservationItem> raw = source.stream().map(input -> {
			Objects.requireNonNull(input, "Stock items cannot contain null");
			return new StockReservationItem(input.productVariantId(), input.quantity());
		}).toList();
		return StockReservation.normalizeItems(raw);
	}
}
