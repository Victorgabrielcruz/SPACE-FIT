package com.spacefit.catalog.domain.stock;

import com.spacefit.catalog.domain.DomainValidationException;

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
 * Cabeçalho de uma reserva de estoque vinculada a uma referência externa
 * (por exemplo, um pedido). Agrega os {@link StockReservationItem} reservados
 * e controla seu ciclo de vida através de {@link StockReservationStatus},
 * garantindo que a transição para os estados terminais {@code CONSUMED} ou
 * {@code RELEASED} seja única e consistente com os timestamps registrados.
 */
public final class StockReservation {

	private final UUID id;
	private final StockReference reference;
	private StockReservationStatus status;
	private final Instant createdAt;
	private Instant consumedAt;
	private Instant releasedAt;
	private final List<StockReservationItem> items;

	/**
	 * Constrói e valida a reserva de estoque a partir de seus componentes.
	 *
	 * @param id identificador da reserva
	 * @param reference referência externa vinculada à reserva
	 * @param status status atual da reserva
	 * @param createdAt instante de criação da reserva
	 * @param consumedAt instante de consumo da reserva, se aplicável
	 * @param releasedAt instante de liberação da reserva, se aplicável
	 * @param items itens reservados
	 * @throws DomainValidationException se algum campo obrigatório for nulo, os
	 *         itens forem inválidos ou o status estiver inconsistente com os timestamps
	 */
	private StockReservation(UUID id, StockReference reference, StockReservationStatus status,
			Instant createdAt, Instant consumedAt, Instant releasedAt,
			Collection<StockReservationItem> items) {
		this.id = Objects.requireNonNull(id, "Reservation id is required");
		this.reference = Objects.requireNonNull(reference, "Reservation reference is required");
		this.status = Objects.requireNonNull(status, "Reservation status is required");
		this.createdAt = Objects.requireNonNull(createdAt, "Reservation creation timestamp is required");
		this.consumedAt = consumedAt;
		this.releasedAt = releasedAt;
		this.items = new ArrayList<>(normalizeItems(items));
		validateTerminalState();
	}

	/**
	 * Cria uma nova reserva de estoque no status {@link StockReservationStatus#RESERVED}.
	 *
	 * @param id identificador da nova reserva
	 * @param reference referência externa vinculada à reserva
	 * @param items itens a reservar
	 * @param now instante de criação
	 * @return a nova reserva criada
	 * @throws DomainValidationException se os itens forem inválidos ou ausentes
	 */
	public static StockReservation create(UUID id, StockReference reference,
			Collection<StockReservationItem> items, Instant now) {
		return new StockReservation(id, reference, StockReservationStatus.RESERVED,
				now, null, null, items);
	}

	/**
	 * Reconstrói uma reserva existente a partir de dados persistidos, sem
	 * reaplicar regras de criação.
	 *
	 * @param id identificador da reserva
	 * @param reference referência externa vinculada à reserva
	 * @param status status atual da reserva
	 * @param createdAt instante de criação original
	 * @param consumedAt instante de consumo, se aplicável
	 * @param releasedAt instante de liberação, se aplicável
	 * @param items itens reservados
	 * @return a reserva reconstruída
	 * @throws DomainValidationException se os dados persistidos forem inconsistentes
	 */
	public static StockReservation restore(UUID id, StockReference reference,
			StockReservationStatus status, Instant createdAt, Instant consumedAt,
			Instant releasedAt, Collection<StockReservationItem> items) {
		return new StockReservation(id, reference, status, createdAt, consumedAt, releasedAt, items);
	}

	/**
	 * Verifica se um novo conjunto de itens solicitado é idêntico ao já
	 * registrado nesta reserva, permitindo reprocessamento idempotente do
	 * mesmo pedido de reserva.
	 *
	 * @param requestedItems itens solicitados na nova tentativa
	 * @throws ReservationConflictException se o conjunto de itens divergir do original
	 */
	public void requireCompatible(Collection<StockReservationItem> requestedItems) {
		if (!items.equals(normalizeItems(requestedItems))) {
			throw new ReservationConflictException("Reservation retry contains a different item set");
		}
	}

	/**
	 * Marca a reserva como consumida (efetivada), transição terminal e
	 * irreversível a partir do status {@code RESERVED}.
	 *
	 * @param now instante em que o consumo ocorre
	 * @return {@code true} se o status foi alterado; {@code false} se já estava consumida
	 * @throws ReservationConflictException se a reserva já estiver liberada
	 * @throws DomainValidationException se o instante informado preceder a criação da reserva
	 */
	public boolean consume(Instant now) {
		if (status == StockReservationStatus.CONSUMED) {
			return false;
		}
		if (status == StockReservationStatus.RELEASED) {
			throw new ReservationConflictException("Released reservation cannot be consumed");
		}
		requireTerminalTime(now);
		status = StockReservationStatus.CONSUMED;
		consumedAt = now;
		return true;
	}

	/**
	 * Marca a reserva como liberada (desfeita sem consumo), transição terminal
	 * e irreversível a partir do status {@code RESERVED}.
	 *
	 * @param now instante em que a liberação ocorre
	 * @return {@code true} se o status foi alterado; {@code false} se já estava liberada
	 * @throws ReservationConflictException se a reserva já estiver consumida
	 * @throws DomainValidationException se o instante informado preceder a criação da reserva
	 */
	public boolean release(Instant now) {
		if (status == StockReservationStatus.RELEASED) {
			return false;
		}
		if (status == StockReservationStatus.CONSUMED) {
			throw new ReservationConflictException("Consumed reservation cannot be released");
		}
		requireTerminalTime(now);
		status = StockReservationStatus.RELEASED;
		releasedAt = now;
		return true;
	}

	/**
	 * Normaliza uma coleção de itens de reserva, agrupando quantidades por
	 * variante de produto e ordenando o resultado de forma determinística.
	 *
	 * @param source itens de reserva a normalizar
	 * @return lista normalizada, com no máximo um item por variante, ordenada por id
	 * @throws DomainValidationException se a coleção for nula/vazia ou a soma de
	 *         quantidades de alguma variante exceder o intervalo suportado
	 */
	public static List<StockReservationItem> normalizeItems(Collection<StockReservationItem> source) {
		if (source == null || source.isEmpty()) {
			throw new DomainValidationException("Reservation requires at least one item");
		}
		Map<UUID, Long> grouped = new LinkedHashMap<>();
		for (StockReservationItem item : source) {
			Objects.requireNonNull(item, "Reservation items cannot contain null");
			try {
				grouped.merge(item.productVariantId(), item.quantity(), Math::addExact);
			} catch (ArithmeticException exception) {
				throw new DomainValidationException("Reservation item quantity exceeds the supported range");
			}
		}
		return grouped.entrySet().stream()
				.map(entry -> new StockReservationItem(entry.getKey(), entry.getValue()))
				.sorted(Comparator.comparing(item -> item.productVariantId().toString()))
				.toList();
	}

	/** Valida que o status e os timestamps de consumo/liberação estão mutuamente consistentes. */
	private void validateTerminalState() {
		if (consumedAt != null && consumedAt.isBefore(createdAt)
				|| releasedAt != null && releasedAt.isBefore(createdAt)) {
			throw new DomainValidationException("Reservation terminal timestamp cannot precede creation");
		}
		if (status == StockReservationStatus.RESERVED && (consumedAt != null || releasedAt != null)
				|| status == StockReservationStatus.CONSUMED && (consumedAt == null || releasedAt != null)
				|| status == StockReservationStatus.RELEASED && (releasedAt == null || consumedAt != null)) {
			throw new DomainValidationException("Reservation status and timestamps are inconsistent");
		}
	}

	/** Valida que o instante informado para uma transição terminal não precede a criação da reserva. */
	private void requireTerminalTime(Instant now) {
		Objects.requireNonNull(now, "Reservation terminal timestamp is required");
		if (now.isBefore(createdAt)) {
			throw new DomainValidationException("Reservation terminal timestamp cannot precede creation");
		}
	}

	/** Retorna o identificador da reserva. */
	public UUID id() { return id; }
	/** Retorna a referência externa vinculada a esta reserva. */
	public StockReference reference() { return reference; }
	/** Retorna o tipo da referência externa vinculada. */
	public String referenceType() { return reference.type(); }
	/** Retorna o identificador da referência externa vinculada. */
	public UUID referenceId() { return reference.id(); }
	/** Retorna o status atual da reserva. */
	public StockReservationStatus status() { return status; }
	/** Retorna o instante de criação da reserva. */
	public Instant createdAt() { return createdAt; }
	/** Retorna o instante de consumo da reserva, ou {@code null} se ainda não consumida. */
	public Instant consumedAt() { return consumedAt; }
	/** Retorna o instante de liberação da reserva, ou {@code null} se ainda não liberada. */
	public Instant releasedAt() { return releasedAt; }
	/** Retorna os itens reservados, como lista imutável. */
	public List<StockReservationItem> items() { return List.copyOf(items); }
}
