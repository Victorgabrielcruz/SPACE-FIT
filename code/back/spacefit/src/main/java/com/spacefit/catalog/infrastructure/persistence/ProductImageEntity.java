package com.spacefit.catalog.infrastructure.persistence;

import com.spacefit.catalog.domain.product.ProductImage;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.Objects;
import java.util.UUID;

/**
 * Mapeamento JPA da entidade de domínio {@link ProductImage}, representando a persistência de
 * uma imagem associada a um produto na tabela {@code catalog.product_image}.
 */
@Entity
@Table(name = "product_image", schema = "catalog")
class ProductImageEntity {
	@Id private UUID id;
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "product_id", nullable = false) private ProductEntity product;
	@Column(nullable = false, length = 2048) private String url;
	/** Coluna que garante posição única entre as imagens de um mesmo produto. */
	@Column(nullable = false) private int position;
	@Column(name = "is_primary", nullable = false) private boolean primary;

	/** Construtor exigido pelo provedor JPA. */
	protected ProductImageEntity() {}
	/**
	 * @param product produto persistente proprietário
	 * @param image imagem de domínio
	 */
	ProductImageEntity(ProductEntity product, ProductImage image) { this.id = image.id(); this.product = product; apply(image); }
	/** @param image imagem de domínio cujo estado será aplicado */
	void apply(ProductImage image) { url = image.url(); position = image.position(); primary = image.primary(); }
	/** @return identificador da imagem */
	UUID id() { return id; }
	/** @return identificador do produto proprietário */
	UUID productId() { return product.id(); }
	/** @return URL pública da imagem */
	String url() { return url; }
	/** @return posição na galeria */
	int position() { return position; }
	/** @return se esta é a imagem principal */
	boolean primary() { return primary; }
	/** {@inheritDoc} */
	@Override public boolean equals(Object other) { return this == other || other instanceof ProductImageEntity that && Objects.equals(id, that.id); }
	/** {@inheritDoc} */
	@Override public int hashCode() { return Objects.hashCode(id); }
}
