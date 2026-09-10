package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.model.CatalogSummaryView;

import java.math.BigDecimal;

/**
 * Resposta retornada ao administrador com um resumo consolidado do catálogo, usado em
 * painéis (dashboards) administrativos.
 *
 * @param totalProducts    quantidade total de produtos cadastrados no catálogo
 * @param activeProducts   quantidade de produtos atualmente ativos
 * @param featuredProducts quantidade de produtos marcados como destaque
 * @param totalVariants    quantidade total de variantes cadastradas em todos os produtos
 * @param averagePrice     preço médio dos produtos do catálogo
 * @param newThisMonth     quantidade de produtos cadastrados no mês corrente
 */
public record AdminCatalogSummaryResponse(long totalProducts, long activeProducts,
		long featuredProducts, long totalVariants, BigDecimal averagePrice, long newThisMonth) {

	/**
	 * Converte a projeção de aplicação {@link CatalogSummaryView} na resposta de API correspondente.
	 *
	 * @param view projeção com os dados agregados do catálogo
	 * @return resposta de resumo do catálogo pronta para serialização
	 */
	static AdminCatalogSummaryResponse from(CatalogSummaryView view) {
		return new AdminCatalogSummaryResponse(view.totalProducts(), view.activeProducts(),
				view.featuredProducts(), view.totalVariants(), view.averagePrice(), view.newThisMonth());
	}
}
