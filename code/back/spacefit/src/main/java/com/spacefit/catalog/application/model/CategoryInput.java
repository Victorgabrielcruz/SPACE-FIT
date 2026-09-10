package com.spacefit.catalog.application.model;

import java.util.UUID;

/**
 * Comando de entrada para criação ou atualização de uma categoria do catálogo.
 *
 * @param name nome exibido da categoria
 * @param description descrição textual da categoria
 * @param imageUrl URL da imagem já associada à categoria (quando aplicável)
 * @param imageAlt texto alternativo (acessibilidade/SEO) da imagem da categoria
 * @param parentId identificador da categoria pai, ou {@code null} quando se trata de uma categoria raiz
 */
public record CategoryInput(String name, String description, String imageUrl, String imageAlt,
		UUID parentId) {

	/**
	 * Construtor de conveniência para criação de categorias sem imagem associada.
	 *
	 * @param name nome exibido da categoria
	 * @param description descrição textual da categoria
	 * @param parentId identificador da categoria pai, ou {@code null} quando se trata de uma categoria raiz
	 */
	public CategoryInput(String name, String description, UUID parentId) {
		this(name, description, null, null, parentId);
	}
}
