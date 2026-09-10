package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.model.CategoryTreeView;

import java.util.List;
import java.util.UUID;

/**
 * Resposta retornada ao administrador representando um nó da árvore hierárquica de categorias.
 *
 * @param id       identificador único (UUID) da categoria
 * @param name     nome da categoria
 * @param active   indica se a categoria está ativa
 * @param children lista de categorias filhas diretas deste nó na árvore
 */
public record AdminCategoryTreeResponse(UUID id, String name, boolean active,
		List<AdminCategoryTreeResponse> children) {

	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public AdminCategoryTreeResponse {
		children = List.copyOf(children);
	}

	/**
	 * Converte recursivamente a projeção de aplicação {@link CategoryTreeView} na resposta
	 * de API correspondente, incluindo toda a subárvore de categorias filhas.
	 *
	 * @param view projeção com os dados hierárquicos da categoria
	 * @return resposta de árvore de categoria pronta para serialização
	 */
	static AdminCategoryTreeResponse from(CategoryTreeView view) {
		return new AdminCategoryTreeResponse(view.id(), view.name(), view.active(),
				view.children().stream().map(AdminCategoryTreeResponse::from).toList());
	}
}
