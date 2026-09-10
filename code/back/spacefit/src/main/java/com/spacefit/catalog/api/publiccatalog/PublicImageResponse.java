package com.spacefit.catalog.api.publiccatalog;

import com.spacefit.catalog.StorefrontImageView;
import com.spacefit.catalog.application.model.ImageView;

import java.util.UUID;

/**
 * Resposta pública de uma imagem de produto do catálogo, exibida na vitrine
 * (storefront) sem exigir autenticação.
 *
 * @param id identificador da imagem
 * @param url URL pública de acesso ao conteúdo da imagem
 * @param position posição de exibição da imagem entre as demais imagens do item
 * @param primary indica se esta é a imagem principal do item
 */
public record PublicImageResponse(UUID id, String url, int position, boolean primary) {

	/**
	 * Converte a visão de imagem da camada de aplicação para o formato de
	 * resposta pública da API.
	 *
	 * @param view visão de imagem retornada pela camada de aplicação
	 * @return a resposta pública equivalente
	 */
	static PublicImageResponse from(ImageView view) {
		return new PublicImageResponse(view.id(), view.url(), view.position(), view.primary());
	}

	/**
	 * Converte a visão de imagem da vitrine (storefront) para o formato de
	 * resposta pública da API.
	 *
	 * @param view visão de imagem da vitrine
	 * @return a resposta pública equivalente
	 */
	static PublicImageResponse from(StorefrontImageView view) {
		return new PublicImageResponse(view.id(), view.url(), view.position(), view.primary());
	}
}
