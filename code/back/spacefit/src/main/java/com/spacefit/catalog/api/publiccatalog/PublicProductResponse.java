package com.spacefit.catalog.api.publiccatalog;

import com.spacefit.catalog.StorefrontProductView;
import com.spacefit.catalog.application.model.ProductView;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Resposta pública de um produto do catálogo, exibida na vitrine (storefront) sem
 * exigir autenticação. Contém apenas dados públicos do produto: não expõe custo
 * interno, estoque reservado, nem variantes ou produtos inativos/rascunho.
 *
 * @param id identificador do produto
 * @param categoryId identificador da categoria à qual o produto pertence
 * @param name nome de exibição do produto
 * @param description descrição pública do produto
 * @param brand marca do produto
 * @param price preço de tabela do produto
 * @param promotionalPrice preço promocional do produto, ou {@code null} quando não há promoção
 * @param featured indica se o produto está marcado como destaque
 * @param tags lista de tags públicas associadas ao produto
 * @param variants lista de variantes públicas e ativas do produto
 * @param images lista de imagens públicas do produto
 */
public record PublicProductResponse(UUID id, UUID categoryId, String name, String description,
		String brand, BigDecimal price, BigDecimal promotionalPrice, boolean featured,
		List<String> tags, List<PublicVariantResponse> variants, List<PublicImageResponse> images) {

	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public PublicProductResponse {
		variants = List.copyOf(variants);
		images = List.copyOf(images);
		tags = List.copyOf(tags);
	}

	/**
	 * Converte a visão de produto da camada de aplicação para o formato de
	 * resposta pública da API, filtrando apenas as variantes ativas.
	 *
	 * @param view visão de produto retornada pela camada de aplicação
	 * @return a resposta pública equivalente
	 */
	static PublicProductResponse from(ProductView view) {
		BigDecimal effectiveProductPrice = view.promotionalPrice() == null ? view.price() : view.promotionalPrice();
		return new PublicProductResponse(view.id(), view.categoryId(), view.name(), view.description(), view.brand(),
				view.price(), view.promotionalPrice(), view.featured(), view.tags(),
				view.variants().stream().filter(variant -> variant.active())
						.map(variant -> PublicVariantResponse.from(variant, effectiveProductPrice)).toList(),
				view.images().stream().map(PublicImageResponse::from).toList());
	}

	/** Converte o detalhe do produto com o saldo público de cada variante. */
	static PublicProductResponse from(ProductView view, Map<UUID, Long> availableQuantities) {
		BigDecimal effectiveProductPrice = view.promotionalPrice() == null ? view.price() : view.promotionalPrice();
		Map<UUID, Long> quantities = availableQuantities == null ? Map.of() : availableQuantities;
		return new PublicProductResponse(view.id(), view.categoryId(), view.name(), view.description(), view.brand(),
				view.price(), view.promotionalPrice(), view.featured(), view.tags(),
				view.variants().stream().filter(variant -> variant.active())
						.map(variant -> PublicVariantResponse.from(variant, effectiveProductPrice,
								quantities.getOrDefault(variant.id(), 0L))).toList(),
				view.images().stream().map(PublicImageResponse::from).toList());
	}

	/**
	 * Converte a visão de produto da vitrine (storefront) para o formato de
	 * resposta pública da API.
	 *
	 * @param view visão de produto da vitrine
	 * @return a resposta pública equivalente
	 */
	static PublicProductResponse from(StorefrontProductView view) {
		return new PublicProductResponse(view.id(), view.categoryId(), view.name(), view.description(), view.brand(),
				view.price(), view.promotionalPrice(), view.featured(), view.tags(),
				view.variants().stream().map(PublicVariantResponse::from).toList(),
				view.images().stream().map(PublicImageResponse::from).toList());
	}
}
