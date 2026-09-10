package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.model.CategoryInput;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * Payload enviado pelo administrador para atualizar os dados de uma categoria existente no catálogo.
 *
 * @param name nome da categoria
 * @param description descrição da categoria
 * @param imageUrl URL da imagem de exibição da categoria
 * @param imageAlt texto alternativo (acessibilidade/SEO) da imagem da categoria
 * @param parentId identificador da categoria pai; {@code null} indica que a categoria é uma categoria raiz
 */
public record UpdateCategoryRequest(
		@NotBlank @Size(max = 120) String name,
		@Size(max = 500) String description,
		@Size(max = 2048) String imageUrl,
		@Size(max = 180) String imageAlt,
		UUID parentId) {

	/**
	 * Converte esta requisição no modelo de entrada {@link CategoryInput} utilizado pela camada de aplicação.
	 *
	 * @return instância de {@link CategoryInput} com os dados desta requisição
	 */
	CategoryInput toInput() {
		return new CategoryInput(name, description, imageUrl, imageAlt, parentId);
	}
}
