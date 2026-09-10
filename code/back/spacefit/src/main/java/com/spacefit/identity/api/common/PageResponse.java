package com.spacefit.identity.api.common;

import com.spacefit.identity.application.model.PageResult;

import java.util.List;
import java.util.function.Function;

/**
 * DTO genérico de resposta paginada, utilizado por endpoints da API que retornam coleções de
 * itens em páginas (ex.: listagem de usuários e registros de auditoria).
 *
 * @param <T> tipo dos itens contidos na página
 * @param content lista de itens da página atual (imutável)
 * @param page número da página atual, iniciando em 0
 * @param size quantidade máxima de itens por página
 * @param totalElements quantidade total de elementos disponíveis em todas as páginas
 * @param totalPages quantidade total de páginas disponíveis
 */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

	/**
	 * Construtor compacto que garante a imutabilidade da lista de conteúdo.
	 */
	public PageResponse {
		content = List.copyOf(content);
	}

	/**
	 * Converte um {@link PageResult} de aplicação em um {@link PageResponse} da API, aplicando a
	 * função de mapeamento informada a cada elemento do conteúdo.
	 *
	 * @param <S> tipo de origem dos elementos, conforme retornado pela camada de aplicação
	 * @param <T> tipo de destino dos elementos, após o mapeamento para DTO de resposta
	 * @param result resultado paginado retornado pela camada de aplicação
	 * @param mapper função utilizada para converter cada elemento de {@code S} para {@code T}
	 * @return novo {@link PageResponse} contendo os elementos mapeados e os metadados de paginação
	 */
	public static <S, T> PageResponse<T> from(PageResult<S> result, Function<S, T> mapper) {
		return new PageResponse<>(result.content().stream().map(mapper).toList(), result.page(), result.size(),
				result.totalElements(), result.totalPages());
	}
}
