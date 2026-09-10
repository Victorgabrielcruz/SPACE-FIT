package com.spacefit.catalog.application.model;

/**
 * Contagem de produtos vinculados a uma categoria, distinguindo o total de produtos cadastrados
 * do subconjunto que está atualmente ativo (disponível para venda).
 *
 * <p>O construtor compacto valida que ambos os valores sejam não negativos e que a quantidade de
 * produtos ativos nunca exceda o total, lançando {@link IllegalArgumentException} caso contrário.</p>
 *
 * @param total quantidade total de produtos associados à categoria
 * @param active quantidade de produtos ativos associados à categoria
 */
public record CategoryProductCount(long total, long active) {
	/** Instância representando ausência de produtos (total e ativos iguais a zero). */
	public static final CategoryProductCount ZERO = new CategoryProductCount(0, 0);

	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public CategoryProductCount {
		if (total < 0 || active < 0 || active > total) {
			throw new IllegalArgumentException("Invalid category product counts");
		}
	}
}
