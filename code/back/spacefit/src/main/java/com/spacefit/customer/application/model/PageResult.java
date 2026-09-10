package com.spacefit.customer.application.model;

import java.util.List;

/**
 * Resultado paginado genérico retornado pelas consultas administrativas de
 * clientes.
 *
 * @param <T> tipo do conteúdo paginado
 * @param content itens da página atual, como lista imutável
 * @param page número da página atual, começando em zero
 * @param size quantidade de itens por página
 * @param totalElements total de elementos em todas as páginas
 */
public record PageResult<T>(List<T> content, int page, int size, long totalElements) {

	/** Garante que o conteúdo da página seja armazenado como lista imutável. */
	public PageResult {
		content = List.copyOf(content);
	}

	/**
	 * Calcula o número total de páginas com base em {@code totalElements} e
	 * {@code size}.
	 *
	 * @return o total de páginas, ou zero se não houver elementos
	 */
	public int totalPages() {
		return totalElements == 0 ? 0 : (int) Math.ceil((double) totalElements / size);
	}
}
