package com.spacefit.catalog;

import java.util.UUID;

/**
 * Projeção pública de uma imagem de produto usada na composição da vitrine (storefront).
 *
 * @param id identificador da imagem
 * @param url URL da imagem
 * @param position posição de exibição da imagem na galeria do produto
 * @param primary indica se esta é a imagem principal do produto
 */
public record StorefrontImageView(UUID id, String url, int position, boolean primary) {}
