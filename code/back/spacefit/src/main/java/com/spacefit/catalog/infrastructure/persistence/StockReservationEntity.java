package com.spacefit.catalog.infrastructure.persistence;

import com.spacefit.catalog.domain.stock.StockReservation;
import com.spacefit.catalog.domain.stock.StockReservationStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Mapeamento JPA da entidade de domínio {@link StockReservation}, representando a persistência
 * de uma reserva de estoque vinculada a uma referência externa (por exemplo, um pedido) na
 * tabela {@code catalog.stock_reservation}, junto com seus itens reservados.
 */
@Entity
@Table(name = "stock_reservation", schema = "catalog")
class StockReservationEntity {
	@Id private UUID id;
	/** Coluna que, junto com {@code reference_id}, forma a chave única de referência externa. */
	@Column(name = "reference_type", nullable = false, length = 64) private String referenceType;
	@Column(name = "reference_id", nullable = false) private UUID referenceId;
	@Enumerated(EnumType.STRING) @Column(nullable = false, length = 16) private StockReservationStatus status;
	@Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
	@Column(name = "consumed_at") private Instant consumedAt;
	@Column(name = "released_at") private Instant releasedAt;
	@OneToMany(mappedBy = "reservation", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<StockReservationItemEntity> items = new ArrayList<>();

	/** Construtor exigido pelo provedor JPA. */
	protected StockReservationEntity() {}
	/** @param reservation reserva de domínio usada para inicializar a entidade */
	StockReservationEntity(StockReservation reservation) { id = reservation.id(); apply(reservation); }
	/** @param reservation reserva de domínio cujo estado será aplicado */
	void apply(StockReservation reservation) {
		referenceType = reservation.referenceType(); referenceId = reservation.referenceId(); status = reservation.status();
		createdAt = reservation.createdAt(); consumedAt = reservation.consumedAt(); releasedAt = reservation.releasedAt();
		if (items.isEmpty()) {
			reservation.items().forEach(item -> items.add(new StockReservationItemEntity(this,
					UUID.nameUUIDFromBytes((id + ":" + item.productVariantId()).getBytes(StandardCharsets.UTF_8)), item.productVariantId(), item.quantity())));
		}
	}
	/** @return identificador persistido da reserva */
	UUID id() { return id; }
	/** @return tipo da referência externa */
	String referenceType() { return referenceType; }
	/** @return identificador da referência externa */
	UUID referenceId() { return referenceId; }
	/** @return estado persistido da reserva */
	StockReservationStatus status() { return status; }
	/** @return instante de criação */
	Instant createdAt() { return createdAt; }
	/** @return instante de consumo, ou {@code null} */
	Instant consumedAt() { return consumedAt; }
	/** @return instante de liberação, ou {@code null} */
	Instant releasedAt() { return releasedAt; }
	/** @return itens persistidos ordenados pelo identificador da variante */
	List<StockReservationItemEntity> items() { return items.stream().sorted(Comparator.comparing(item -> item.productVariantId().toString())).toList(); }
}

/**
 * Mapeamento JPA de um item de uma reserva de estoque, representando a quantidade reservada de
 * uma variante de produto específica na tabela {@code catalog.stock_reservation_item}.
 */
@Entity
@Table(name = "stock_reservation_item", schema = "catalog")
class StockReservationItemEntity {
	@Id private UUID id;
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "reservation_id", nullable = false) private StockReservationEntity reservation;
	@Column(name = "product_variant_id", nullable = false) private UUID productVariantId;
	@Column(nullable = false) private long quantity;
	/** Construtor exigido pelo provedor JPA. */
	protected StockReservationItemEntity() {}
	/**
	 * @param reservation reserva proprietária do item
	 * @param id identificador persistente do item
	 * @param productVariantId identificador da variante reservada
	 * @param quantity quantidade reservada
	 */
	StockReservationItemEntity(StockReservationEntity reservation, UUID id, UUID productVariantId, long quantity) { this.reservation = reservation; this.id = id; this.productVariantId = productVariantId; this.quantity = quantity; }
	/** @return identificador da variante reservada */
	UUID productVariantId() { return productVariantId; }
	/** @return quantidade reservada */
	long quantity() { return quantity; }
}
