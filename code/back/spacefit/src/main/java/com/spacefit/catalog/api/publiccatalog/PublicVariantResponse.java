package com.spacefit.catalog.api.publiccatalog;

import com.spacefit.catalog.StorefrontVariantView;
import com.spacefit.catalog.application.model.VariantView;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Resposta pública de uma variante de produto do catálogo, exibida na vitrine
 * (storefront) sem exigir autenticação. Contém apenas dados públicos da variante,
 * sem custo interno nem estoque reservado.
 *
 * @param id identificador da variante
 * @param sku código SKU da variante
 * @param color cor da variante
 * @param size tamanho da variante
 * @param barcode código de barras da variante
 * @param price preço efetivo da variante, resolvido a partir do preço próprio ou do produto
 */
public record PublicVariantResponse(UUID id, String sku, String color, String size,
		String barcode, BigDecimal price, long availableQuantity) {

	/**
	 * Converte a visão de variante da camada de aplicação para o formato de
	 * resposta pública da API, usando o preço do produto quando a variante não
	 * possui preço próprio definido.
	 *
	 * @param view visão de variante retornada pela camada de aplicação
	 * @param productPrice preço efetivo do produto, usado como valor de referência
	 * @return a resposta pública equivalente
	 */
	static PublicVariantResponse from(VariantView view, BigDecimal productPrice) {
		return new PublicVariantResponse(view.id(), view.sku(), view.color(), view.size(),
				view.barcode(), view.price() == null ? productPrice : view.price(), 0);
	}

	/**
	 * Converte a visão de variante da vitrine (storefront) para o formato de
	 * resposta pública da API.
	 *
	 * @param view visão de variante da vitrine
	 * @return a resposta pública equivalente
	 */
	static PublicVariantResponse from(StorefrontVariantView view) {
		return new PublicVariantResponse(view.id(), view.sku(), view.color(), view.size(),
				view.barcode(), view.price(), 0);
	}

	/** Converte uma variante do detalhe público incluindo somente o saldo vendável. */
	static PublicVariantResponse from(VariantView view, BigDecimal productPrice, long availableQuantity) {
		return new PublicVariantResponse(view.id(), view.sku(), view.color(), view.size(), view.barcode(),
				view.price() == null ? productPrice : view.price(), Math.max(0, availableQuantity));
	}
}
