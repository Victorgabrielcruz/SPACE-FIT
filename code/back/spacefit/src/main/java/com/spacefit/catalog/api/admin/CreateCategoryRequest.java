package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.model.CategoryInput;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * Payload enviado pelo administrador para criar uma nova categoria de produtos.
 *
 * @param name        nome da categoria, obrigatório e limitado a 120 caracteres
 * @param description descrição da categoria, limitada a 500 caracteres
 * @param imageUrl    URL da imagem representativa da categoria, limitada a 2048 caracteres
 * @param imageAlt    texto alternativo da imagem da categoria, limitado a 180 caracteres
 * @param parentId    identificador (UUID) da categoria pai, ou {@code null} para criar uma categoria raiz
 */
public record CreateCategoryRequest(
		@NotBlank @Size(max = 120) String name,
		@Size(max = 500) String description,
		@Size(max = 2048) String imageUrl,
		@Size(max = 180) String imageAlt,
		UUID parentId) {

	/**
	 * Converte esta requisição no comando de aplicação {@link CategoryInput} usado para
	 * criar a categoria.
	 *
	 * @return objeto de entrada com os dados da categoria a ser criada
	 */
	CategoryInput toInput() {
		return new CategoryInput(name, description, imageUrl, imageAlt, parentId);
	}
}
