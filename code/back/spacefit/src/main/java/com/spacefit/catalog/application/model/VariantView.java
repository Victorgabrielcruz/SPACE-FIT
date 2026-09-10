package com.spacefit.catalog.application.model;

import com.spacefit.catalog.domain.product.ProductVariant;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * View de leitura de uma variante (SKU) de produto.
 *
 * @param id identificador único da variante
 * @param productId identificador do produto ao qual a variante pertence
 * @param sku código SKU único da variante
 * @param color cor da variante
 * @param size tamanho da variante
 * @param barcode código de barras da variante
 * @param cost custo unitário de aquisição da variante
 * @param price preço unitário de venda da variante
 * @param primary indica se esta é a variante principal/padrão do produto
 * @param active indica se a variante está ativa (disponível para venda)
 * @param version número de versão utilizado para controle de concorrência otimista
 */
public record VariantView(UUID id, UUID productId, String sku, String color, String size,
		String barcode, BigDecimal cost, BigDecimal price, boolean primary, boolean active, long version) {

	/**
	 * Cria uma {@code VariantView} a partir de uma entidade de domínio {@link ProductVariant}.
	 *
	 * @param variant entidade de variante de produto do domínio a ser convertida
	 * @return view correspondente à variante informada
	 */
	public static VariantView from(ProductVariant variant) {
		return new VariantView(variant.id(), variant.productId(), variant.sku(), variant.color(),
				variant.size(), variant.barcode(), variant.cost(), variant.price(), variant.primary(),
				variant.active(), variant.version());
	}
}
