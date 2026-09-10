package com.spacefit.catalog.api.common;

import com.spacefit.catalog.application.model.PageResult;

import java.util.List;
import java.util.function.Function;

/**
 * Formato padronizado do corpo de resposta HTTP retornado pela API do catálogo
 * para endpoints que expõem listagens paginadas.
 *
 * @param <T> tipo dos itens contidos na página
 * @param content elementos da página atual
 * @param page número da página atual (indexado a partir de zero)
 * @param size quantidade máxima de elementos por página
 * @param totalElements quantidade total de elementos disponíveis em todas as páginas
 * @param totalPages quantidade total de páginas disponíveis
 */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public PageResponse {
		content = List.copyOf(content);
	}

	/**
	 * Cria uma {@link PageResponse} a partir de um {@link PageResult} da camada de
	 * aplicação, aplicando {@code mapper} para converter cada item do conteúdo para
	 * o tipo de resposta desejado.
	 *
	 * @param <S> tipo de origem dos itens do resultado paginado
	 * @param <T> tipo de destino dos itens da resposta
	 * @param result resultado paginado retornado pela camada de aplicação
	 * @param mapper função de conversão de cada item de {@code S} para {@code T}
	 * @return a resposta paginada equivalente, com o conteúdo já convertido
	 */
	public static <S, T> PageResponse<T> from(PageResult<S> result, Function<S, T> mapper) {
		int pages = result.size() == 0 ? 0 : (int) Math.ceil((double) result.totalElements() / result.size());
		return new PageResponse<>(result.content().stream().map(mapper).toList(), result.page(), result.size(),
				result.totalElements(), pages);
	}
}
