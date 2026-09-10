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
	@Column(length = 500) private String reason;
	@Column(name = "created_by") private UUID createdBy;
	@Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;

	protected StockMovementEntity() {}
	StockMovementEntity(StockMovement movement) { id = movement.id(); productVariantId = movement.productVariantId(); type = movement.type(); quantity = movement.quantity(); previousQuantity = movement.previousQuantity(); newQuantity = movement.newQuantity(); previousReservedQuantity = movement.previousReservedQuantity(); newReservedQuantity = movement.newReservedQuantity(); referenceType = movement.referenceType(); referenceId = movement.referenceId(); reason = movement.reason(); createdBy = movement.createdBy(); createdAt = movement.createdAt(); }
	UUID id() { return id; }
	UUID productVariantId() { return productVariantId; }
	StockMovementType type() { return type; }
	long quantity() { return quantity; }
	long previousQuantity() { return previousQuantity; }
	long newQuantity() { return newQuantity; }
	long previousReservedQuantity() { return previousReservedQuantity; }
	long newReservedQuantity() { return newReservedQuantity; }
	String referenceType() { return referenceType; }
	UUID referenceId() { return referenceId; }
	String reason() { return reason; }
	UUID createdBy() { return createdBy; }
	Instant createdAt() { return createdAt; }
}
