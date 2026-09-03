package com.spacefit.catalog.infrastructure.persistence;

import com.spacefit.catalog.domain.stock.Stock;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "stock", schema = "catalog")
class StockEntity {
	@Id private UUID id;
	@Column(name = "product_variant_id", nullable = false, unique = true) private UUID productVariantId;
	@Column(nullable = false) private long quantity;
	@Column(name = "reserved_quantity", nullable = false) private long reservedQuantity;
	@Column(name = "minimum_stock", nullable = false) private long minimumStock;
	@Column(name = "updated_at", nullable = false) private Instant updatedAt;
	@Version @Column(nullable = false) private long version;

	protected StockEntity() {}
	StockEntity(Stock stock) { id = stock.id(); apply(stock); }
	void apply(Stock stock) { productVariantId = stock.productVariantId(); quantity = stock.quantity(); reservedQuantity = stock.reservedQuantity(); minimumStock = stock.minimumStock(); updatedAt = stock.updatedAt(); }
	UUID id() { return id; }
	UUID productVariantId() { return productVariantId; }
	long quantity() { return quantity; }
	long reservedQuantity() { return reservedQuantity; }
	long minimumStock() { return minimumStock; }
	Instant updatedAt() { return updatedAt; }
}
