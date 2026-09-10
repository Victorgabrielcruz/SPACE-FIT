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

	/** Construtor exigido pelo provedor JPA. */
	protected ProductVariantEntity() {}
	/**
	 * @param product produto persistente proprietário
	 * @param variant variante de domínio
	 */
	ProductVariantEntity(ProductEntity product, ProductVariant variant) { this.id = variant.id(); this.product = product; this.version = variant.version(); apply(variant); }
	/** @param variant variante de domínio cujo estado será aplicado */
	void apply(ProductVariant variant) { sku = variant.sku(); color = variant.color(); size = variant.size(); barcode = variant.barcode(); cost = variant.cost(); price = variant.price(); primary = variant.primary(); active = variant.active(); }
	/** @return identificador da variante */
	UUID id() { return id; }
	/** @return identificador do produto proprietário */
	UUID productId() { return product.id(); }
	/** @return SKU normalizado */
	String sku() { return sku; }
	/** @return cor da variante */
	String color() { return color; }
	/** @return tamanho da variante */
	String size() { return size; }
	/** @return código de barras, ou {@code null} */
	String barcode() { return barcode; }
	/** @return custo unitário */
	BigDecimal cost() { return cost; }
	/** @return preço específico, ou {@code null} */
	BigDecimal price() { return price; }
	/** @return se esta é a variante principal */
	boolean primary() { return primary; }
	/** @return se a variante está ativa */
	boolean active() { return active; }
	/** @return versão usada pelo bloqueio otimista */
	long version() { return version; }
	/** {@inheritDoc} */
	@Override public boolean equals(Object other) { return this == other || other instanceof ProductVariantEntity that && Objects.equals(id, that.id); }
	/** {@inheritDoc} */
	@Override public int hashCode() { return Objects.hashCode(id); }
}
