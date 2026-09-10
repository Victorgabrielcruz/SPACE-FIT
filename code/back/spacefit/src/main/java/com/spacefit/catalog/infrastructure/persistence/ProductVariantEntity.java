package com.spacefit.catalog.infrastructure.persistence;

import com.spacefit.catalog.domain.product.ProductVariant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

/**
 * Mapeamento JPA da entidade de domínio {@link ProductVariant}, representando a persistência de
 * uma variante (SKU) de um produto na tabela {@code catalog.product_variant}.
 */
@Entity
@Table(name = "product_variant", schema = "catalog")
class ProductVariantEntity {
	@Id private UUID id;
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "product_id", nullable = false) private ProductEntity product;
	/** Código SKU único da variante em todo o catálogo. */
	@Column(nullable = false, length = 64) private String sku;
	@Column(nullable = false, length = 80) private String color;
	@Column(nullable = false, length = 40) private String size;
	/** Código de barras único da variante em todo o catálogo. */
	@Column(length = 128) private String barcode;
	@Column(nullable = false, precision = 19, scale = 2) private BigDecimal cost;
	@Column(precision = 19, scale = 2) private BigDecimal price;
	@Column(name = "is_primary", nullable = false) private boolean primary;
	@Column(nullable = false) private boolean active;
	/** Controle de bloqueio otimista, usado para detectar modificações concorrentes. */
	@Version @Column(nullable = false) private long version;

	protected ProductVariantEntity() {}
	ProductVariantEntity(ProductEntity product, ProductVariant variant) { this.id = variant.id(); this.product = product; this.version = variant.version(); apply(variant); }
	void apply(ProductVariant variant) { sku = variant.sku(); color = variant.color(); size = variant.size(); barcode = variant.barcode(); cost = variant.cost(); price = variant.price(); primary = variant.primary(); active = variant.active(); }
	UUID id() { return id; }
	UUID productId() { return product.id(); }
	String sku() { return sku; }
	String color() { return color; }
	String size() { return size; }
	String barcode() { return barcode; }
	BigDecimal cost() { return cost; }
	BigDecimal price() { return price; }
	boolean primary() { return primary; }
	boolean active() { return active; }
	long version() { return version; }
	@Override public boolean equals(Object other) { return this == other || other instanceof ProductVariantEntity that && Objects.equals(id, that.id); }
	@Override public int hashCode() { return Objects.hashCode(id); }
}
