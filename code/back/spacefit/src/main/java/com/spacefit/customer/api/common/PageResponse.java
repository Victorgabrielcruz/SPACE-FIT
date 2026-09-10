package com.spacefit.customer.api.common;

import com.spacefit.customer.application.model.PageResult;

import java.util.List;
import java.util.function.Function;

/**
 * Envelope de resposta REST genérico para resultados paginados, usado pelos
 * controllers administrativos do módulo Customer.
 *
 * @param <T> tipo do conteúdo paginado exposto na resposta
 * @param content itens da página atual, como lista imutável
 * @param page número da página atual, começando em zero
 * @param size quantidade de itens por página
 * @param totalElements total de elementos em todas as páginas
 * @param totalPages total de páginas disponíveis
 */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

	/** Garante que o conteúdo da página seja armazenado como lista imutável. */
	public PageResponse {
		content = List.copyOf(content);
	}

	/**
	 * Converte um {@link PageResult} da camada de aplicação neste envelope de
	 * resposta, mapeando cada item do conteúdo com a função informada.
	 *
	 * @param <S> tipo de origem dos itens da página
	 * @param <T> tipo de destino dos itens da página
	 * @param result página de aplicação a converter
	 * @param mapper função de conversão de cada item da página
	 * @return o {@link PageResponse} correspondente
	 */
	public static <S, T> PageResponse<T> from(PageResult<S> result, Function<S, T> mapper) {
		return new PageResponse<>(result.content().stream().map(mapper).toList(), result.page(), result.size(),
				result.totalElements(), result.totalPages());
	}
}
