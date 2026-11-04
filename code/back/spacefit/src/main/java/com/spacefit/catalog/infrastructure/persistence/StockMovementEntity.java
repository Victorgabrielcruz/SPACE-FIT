package com.spacefit.catalog.infrastructure.persistence;

import com.spacefit.catalog.domain.stock.StockMovement;
import com.spacefit.catalog.domain.stock.StockMovementType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.time.Instant;
import java.util.UUID;

/**
 * Mapeamento JPA da entidade de domínio {@link StockMovement}, representando a persistência
 * imutável (histórico auditável) de uma movimentação de estoque na tabela
 * {@code catalog.stock_movement}. A anotação {@link Immutable} do Hibernate reforça que, uma vez
 * criado, o registro nunca é atualizado.
 */
@Entity
@Immutable
@Table(name = "stock_movement", schema = "catalog")
class StockMovementEntity {
	@Id private UUID id;
	@Column(name = "product_variant_id", nullable = false) private UUID productVariantId;
	@Enumerated(EnumType.STRING) @Column(nullable = false, length = 32) private StockMovementType type;
	@Column(nullable = false) private long quantity;
	@Column(name = "previous_quantity", nullable = false) private long previousQuantity;
	@Column(name = "new_quantity", nullable = false) private long newQuantity;
	@Column(name = "previous_reserved_quantity", nullable = false) private long previousReservedQuantity;
	@Column(name = "new_reserved_quantity", nullable = false) private long newReservedQuantity;
	@Column(name = "reference_type", length = 64) private String referenceType;
	@Column(name = "reference_id") private UUID referenceId;
    @Column(name = "original_movement_id") private UUID originalMovementId;
	@Column(length = 500) private String reason;
	@Column(name = "created_by") private UUID createdBy;
	@Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;

	/** Construtor exigido pelo provedor JPA. */
	protected StockMovementEntity() {}
	/** @param movement movimentação de domínio a persistir */
    StockMovementEntity(StockMovement movement) { id = movement.id(); productVariantId = movement.productVariantId(); type = movement.type(); quantity = movement.quantity(); previousQuantity = movement.previousQuantity(); newQuantity = movement.newQuantity(); previousReservedQuantity = movement.previousReservedQuantity(); newReservedQuantity = movement.newReservedQuantity(); referenceType = movement.referenceType(); referenceId = movement.referenceId(); originalMovementId = movement.originalMovementId(); reason = movement.reason(); createdBy = movement.createdBy(); createdAt = movement.createdAt(); }
	/** @return identificador da movimentação */
	UUID id() { return id; }
	/** @return identificador da variante afetada */
	UUID productVariantId() { return productVariantId; }
	/** @return tipo da movimentação */
	StockMovementType type() { return type; }
	/** @return quantidade movimentada */
	long quantity() { return quantity; }
	/** @return quantidade física anterior */
	long previousQuantity() { return previousQuantity; }
	/** @return quantidade física posterior */
	long newQuantity() { return newQuantity; }
	/** @return quantidade reservada anterior */
	long previousReservedQuantity() { return previousReservedQuantity; }
	/** @return quantidade reservada posterior */
	long newReservedQuantity() { return newReservedQuantity; }
	/** @return tipo da referência externa, ou {@code null} */
	String referenceType() { return referenceType; }
	/** @return identificador da referência externa, ou {@code null} */
	UUID referenceId() { return referenceId; }
    UUID originalMovementId() { return originalMovementId; }
	/** @return motivo da movimentação, ou {@code null} */
	String reason() { return reason; }
	/** @return identificador do ator responsável, ou {@code null} */
	UUID createdBy() { return createdBy; }
	/** @return instante de criação */
	Instant createdAt() { return createdAt; }
}
