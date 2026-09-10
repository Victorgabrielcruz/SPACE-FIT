package com.spacefit.catalog.api.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Payload enviado pelo administrador para associar uma nova imagem a um produto.
 *
 * @param url      URL da imagem a ser associada ao produto, com no máximo 2048 caracteres
 * @param position posição de exibição da imagem na galeria do produto (0 = primeira posição)
 */
public record AddImageRequest(@NotBlank @Size(max = 2048) String url,
		@PositiveOrZero int position) {}
