package com.spacefit.catalog.application.model;

import java.util.List;
import java.util.UUID;

/**
 * View hierárquica (em árvore) das categorias do catálogo, utilizada para exibir a estrutura
 * completa de navegação com suas subcategorias aninhadas.
 *
 * <p>O construtor compacto torna a lista {@code children} imutável através de
 * {@link List#copyOf(java.util.Collection)}.</p>
 *
 * @param id identificador único da categoria
 * @param name nome exibido da categoria
 * @param active indica se a categoria está ativa (visível/disponível)
 * @param children lista das subcategorias diretas desta categoria, também representadas em árvore
 */
public record CategoryTreeView(UUID id, String name, boolean active, List<CategoryTreeView> children) {

	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public CategoryTreeView {
		children = List.copyOf(children);
	}
}
