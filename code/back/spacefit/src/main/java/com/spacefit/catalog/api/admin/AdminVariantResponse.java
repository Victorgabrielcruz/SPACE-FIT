package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.model.VariantView;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Resposta retornada ao administrador com os dados de uma variante de produto.
 *
 * @param id        identificador único (UUID) da variante
 * @param productId identificador (UUID) do produto ao qual a variante pertence
 * @param sku       código SKU (identificador de unidade de estoque) da variante
 * @param color     cor da variante
 * @param size      tamanho da variante
 * @param barcode   código de barras da variante
 * @param cost      custo de aquisição/produção da variante
 * @param price     preço de venda específico da variante
 * @param primary   indica se esta é a variante principal do produto
 * @param active    indica se a variante está ativa
 * @param version   versão da variante usada para controle de concorrência otimista
 */
public record AdminVariantResponse(UUID id, UUID productId, String sku, String color, String size,
		String barcode, BigDecimal cost, BigDecimal price, boolean primary, boolean active, long version) {

	/**
	 * Converte a projeção de aplicação {@link VariantView} na resposta de API correspondente.
	 *
	 * @param view projeção com os dados da variante
	 * @return resposta de variante pronta para serialização
	 */
	static AdminVariantResponse from(VariantView view) {
		return new AdminVariantResponse(view.id(), view.productId(), view.sku(), view.color(), view.size(),
				view.barcode(), view.cost(), view.price(), view.primary(), view.active(), view.version());
	}
}
