package com.spacefit.catalog.application.model;

import com.spacefit.catalog.domain.label.Label;

import java.time.Instant;
import java.util.UUID;

/**
 * View de leitura de uma etiqueta (label) de identificação de uma variante de produto.
 *
 * @param id identificador único da etiqueta
 * @param productVariantId identificador da variante (SKU) à qual a etiqueta está associada
 * @param code código legível (human-readable) da etiqueta
 * @param barcode código de barras da etiqueta
 * @param active indica se a etiqueta está ativa (em uso)
 * @param createdAt instante de criação da etiqueta
 */
public record LabelView(UUID id, UUID productVariantId, String code, String barcode,
		boolean active, Instant createdAt) {

	/**
	 * Cria uma {@code LabelView} a partir de uma entidade de domínio {@link Label}.
	 *
	 * @param label entidade de etiqueta do domínio a ser convertida
	 * @return view correspondente à etiqueta informada
	 */
	public static LabelView from(Label label) {
		return new LabelView(label.id(), label.productVariantId(), label.code().value(),
				label.barcode(), label.active(), label.createdAt());
	}
}
