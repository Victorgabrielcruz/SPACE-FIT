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
	protected LabelEntity() {}
	LabelEntity(Label label) { id = label.id(); apply(label); }
	void apply(Label label) { productVariantId = label.productVariantId(); code = label.code().value(); barcode = label.barcode(); active = label.active(); createdAt = label.createdAt(); }
	UUID id() { return id; }
	UUID productVariantId() { return productVariantId; }
	String code() { return code; }
	String barcode() { return barcode; }
	boolean active() { return active; }
	Instant createdAt() { return createdAt; }
}
