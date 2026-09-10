package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.model.LabelView;

import java.time.Instant;
import java.util.UUID;

/**
 * Resposta retornada ao administrador com os dados de uma etiqueta (label) de identificação
 * gerada para uma variante de produto.
 *
 * @param id               identificador único (UUID) da etiqueta
 * @param productVariantId identificador (UUID) da variante do produto associada à etiqueta
 * @param code             código de identificação da etiqueta
 * @param barcode          código de barras impresso na etiqueta
 * @param active           indica se a etiqueta está ativa
 * @param createdAt        instante de criação da etiqueta
 */
public record AdminLabelResponse(UUID id, UUID productVariantId, String code, String barcode,
		boolean active, Instant createdAt) {

	/**
	 * Converte a projeção de aplicação {@link LabelView} na resposta de API correspondente.
	 *
	 * @param view projeção com os dados da etiqueta
	 * @return resposta de etiqueta pronta para serialização
	 */
	static AdminLabelResponse from(LabelView view) {
		return new AdminLabelResponse(view.id(), view.productVariantId(), view.code(), view.barcode(),
				view.active(), view.createdAt());
	}
}
