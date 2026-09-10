package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.model.ImageView;

import java.util.UUID;

/**
 * Resposta retornada ao administrador com os dados de uma imagem associada a um produto.
 *
 * @param id        identificador único (UUID) da imagem
 * @param productId identificador (UUID) do produto ao qual a imagem pertence
 * @param url       URL de acesso à imagem
 * @param position  posição de exibição da imagem na galeria do produto
 * @param primary   indica se esta é a imagem principal (capa) do produto
 */
public record AdminImageResponse(UUID id, UUID productId, String url, int position, boolean primary) {

	/**
	 * Converte a projeção de aplicação {@link ImageView} na resposta de API correspondente.
	 *
	 * @param view projeção com os dados da imagem
	 * @return resposta de imagem pronta para serialização
	 */
	static AdminImageResponse from(ImageView view) {
		return new AdminImageResponse(view.id(), view.productId(), view.url(), view.position(), view.primary());
	}
}
