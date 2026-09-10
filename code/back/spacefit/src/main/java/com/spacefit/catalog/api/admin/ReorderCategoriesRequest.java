package com.spacefit.catalog.api.admin;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

/**
 * Payload enviado pelo administrador para reordenar as categorias filhas de uma mesma categoria pai
 * (ou as categorias raiz), definindo a nova ordem de exibição no catálogo.
 *
 * @param parentId identificador da categoria pai cujas categorias filhas serão reordenadas;
 *                 {@code null} indica que a reordenação se aplica às categorias raiz
 * @param orderedCategoryIds lista com os identificadores das categorias na nova ordem desejada
 */
public record ReorderCategoriesRequest(UUID parentId,
		@NotEmpty List<@NotNull UUID> orderedCategoryIds) {
	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public ReorderCategoriesRequest {
		orderedCategoryIds = orderedCategoryIds == null ? null : List.copyOf(orderedCategoryIds);
	}
}
