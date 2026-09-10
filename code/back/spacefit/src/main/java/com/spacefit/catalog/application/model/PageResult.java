package com.spacefit.catalog.application.model;

import java.util.List;

/**
 * Resultado paginado genérico retornado pelas consultas do módulo de catálogo, encapsulando
 * o conteúdo da página atual junto com os metadados necessários para navegação.
 *
 * <p>O construtor compacto torna a lista {@code content} imutável através de
 * {@link List#copyOf(java.util.Collection)}.</p>
 *
 * @param <T> tipo dos elementos contidos na página
 * @param content elementos retornados para a página atual
 * @param page número da página atual (0-indexado)
 * @param size quantidade de itens por página
 * @param totalElements quantidade total de elementos disponíveis em todas as páginas
 */
public record PageResult<T>(List<T> content, int page, int size, long totalElements) {

	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public PageResult {
		content = List.copyOf(content);
	}
}
