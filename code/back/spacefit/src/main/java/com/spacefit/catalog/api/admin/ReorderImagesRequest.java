package com.spacefit.catalog.api.admin;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

/**
 * Payload enviado pelo administrador para reordenar as imagens de um produto, definindo a nova
 * ordem de exibição na galeria de imagens.
 *
 * @param imageIds lista com os identificadores das imagens na nova ordem desejada
 */
public record ReorderImagesRequest(@NotEmpty List<@NotNull UUID> imageIds) {

	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public ReorderImagesRequest {
		imageIds = imageIds == null ? null : List.copyOf(imageIds);
	}
}
