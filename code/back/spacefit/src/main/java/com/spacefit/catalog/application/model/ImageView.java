package com.spacefit.catalog.application.model;

import com.spacefit.catalog.domain.product.ProductImage;

import java.util.UUID;

/**
 * View de leitura de uma imagem de produto, expondo a URL pública e a posição de exibição
 * na galeria.
 *
 * @param id identificador único da imagem
 * @param productId identificador do produto ao qual a imagem pertence
 * @param url URL pública de acesso à imagem
 * @param position posição de exibição da imagem na galeria do produto
 * @param primary indica se esta é a imagem principal (capa) do produto
 */
public record ImageView(UUID id, UUID productId, String url, int position, boolean primary) {

	/**
	 * Cria uma {@code ImageView} a partir de uma entidade de domínio {@link ProductImage}.
	 *
	 * @param image entidade de imagem de produto do domínio a ser convertida
	 * @return view correspondente à imagem informada
	 */
	public static ImageView from(ProductImage image) {
		return new ImageView(image.id(), image.productId(), image.url(), image.position(), image.primary());
	}
}
