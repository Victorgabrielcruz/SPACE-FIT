package com.spacefit.catalog.application.model;

import java.math.BigDecimal;

/**
 * View de leitura com o resumo agregado do catálogo de produtos, utilizado em painéis
 * administrativos para exibir indicadores gerais sem a necessidade de percorrer toda a base.
 *
 * <p>O construtor compacto garante que {@code averagePrice} nunca seja {@code null},
 * substituindo-o por {@link BigDecimal#ZERO} quando necessário.</p>
 *
 * @param totalProducts quantidade total de produtos cadastrados no catálogo
 * @param activeProducts quantidade de produtos atualmente ativos (disponíveis para venda)
 * @param featuredProducts quantidade de produtos marcados como destaque
 * @param totalVariants quantidade total de variantes (SKUs) existentes entre todos os produtos
 * @param averagePrice preço médio dos produtos do catálogo
 * @param newThisMonth quantidade de produtos criados no mês corrente
 */
public record CatalogSummaryView(long totalProducts, long activeProducts, long featuredProducts,
		long totalVariants, BigDecimal averagePrice, long newThisMonth) {

	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public CatalogSummaryView {
		averagePrice = averagePrice == null ? BigDecimal.ZERO : averagePrice;
	}
}
