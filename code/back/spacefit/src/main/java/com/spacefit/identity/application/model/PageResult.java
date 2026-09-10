package com.spacefit.identity.application.model;

import java.util.List;

/**
 * Resultado genérico de uma consulta paginada, contendo o conteúdo da página
 * atual e as informações necessárias para calcular a paginação completa.
 *
 * @param <T>           tipo dos elementos contidos na página
 * @param content       conteúdo (itens) da página atual; sempre imutável
 * @param page          número da página atual, começando em 0
 * @param size          tamanho máximo de itens por página
 * @param totalElements número total de elementos encontrados em toda a consulta
 *                      (não apenas nesta página)
 */
public record PageResult<T>(List<T> content, int page, int size, long totalElements) {

	/**
	 * Construtor compacto que garante a imutabilidade da lista de conteúdo.
	 */
	public PageResult {
		content = List.copyOf(content);
	}

	/**
	 * Calcula o número total de páginas com base no total de elementos e no
	 * tamanho de página configurado.
	 *
	 * @return o número total de páginas, ou 0 se não houver elementos
	 */
	public int totalPages() {
		return totalElements == 0 ? 0 : (int) Math.ceil((double) totalElements / size);
	}
}
