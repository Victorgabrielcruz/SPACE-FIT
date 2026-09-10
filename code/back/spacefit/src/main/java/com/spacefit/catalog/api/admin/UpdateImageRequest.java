package com.spacefit.catalog.api.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Payload enviado pelo administrador para atualizar a URL de uma imagem existente associada a um produto.
 *
 * @param url nova URL da imagem
 */
public record UpdateImageRequest(@NotBlank @Size(max = 2048) String url) {}
