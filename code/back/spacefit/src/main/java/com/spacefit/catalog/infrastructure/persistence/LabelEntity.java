package com.spacefit.catalog.infrastructure.persistence;

import com.spacefit.catalog.domain.label.Label;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * Mapeamento JPA da entidade de domínio {@link Label}, representando a persistência de uma
 * etiqueta física emitida para uma variante de produto na tabela {@code catalog.label}.
 */
@Entity
@Table(name = "label", schema = "catalog")
class LabelEntity {
	@Id private UUID id;
	/** Coluna que garante que cada variante de produto possua no máximo uma etiqueta. */
	@Column(name = "product_variant_id", nullable = false, unique = true) private UUID productVariantId;
	/** Código único da etiqueta, usado como identificador legível/curto (chave única). */
	@Column(nullable = false, unique = true, length = 11) private String code;
	/** Código de barras único impresso na etiqueta (chave única). */
	@Column(nullable = false, unique = true, length = 128) private String barcode;
	@Column(nullable = false) private boolean active;
	@Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
	/** Construtor exigido pelo provedor JPA. */
	protected LabelEntity() {}
	/** @param label etiqueta de domínio usada para inicializar a entidade */
	LabelEntity(Label label) { id = label.id(); apply(label); }
	/** @param label etiqueta de domínio cujo estado será aplicado */
	void apply(Label label) { productVariantId = label.productVariantId(); code = label.code().value(); barcode = label.barcode(); active = label.active(); createdAt = label.createdAt(); }
	/** @return identificador da etiqueta */
	UUID id() { return id; }
	/** @return identificador da variante associada */
	UUID productVariantId() { return productVariantId; }
	/** @return código legível da etiqueta */
	String code() { return code; }
	/** @return código de barras */
	String barcode() { return barcode; }
	/** @return se a etiqueta está ativa */
	boolean active() { return active; }
	/** @return instante de criação */
	Instant createdAt() { return createdAt; }
}
