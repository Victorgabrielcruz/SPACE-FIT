package com.spacefit.catalog;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Projeção pública de produto usada na composição da vitrine (storefront), sem estado de
 * persistência ou administrativo interno.
 *
 * @param id identificador do produto
 * @param categoryId identificador da categoria à qual o produto pertence
 * @param name nome do produto
 * @param description descrição do produto exibida na vitrine
 * @param brand marca do produto
 * @param price preço base do produto
 * @param promotionalPrice preço promocional do produto, ou {@code null} quando não há promoção vigente
 * @param featured indica se o produto deve ser destacado na vitrine
 * @param tags etiquetas (tags) associadas ao produto
 * @param variants variantes públicas do produto
 * @param images imagens públicas do produto
 */
public record StorefrontProductView(UUID id, UUID categoryId, String name, String description,
		String brand, BigDecimal price, BigDecimal promotionalPrice, boolean featured,
		List<String> tags, List<StorefrontVariantView> variants, List<StorefrontImageView> images) {

	/**
	 * Garante que as listas de tags, variantes e imagens sejam imutáveis.
	 */
	public StorefrontProductView {
		tags = List.copyOf(tags);
		variants = List.copyOf(variants);
		images = List.copyOf(images);
	}
}
