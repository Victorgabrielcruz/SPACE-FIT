package com.spacefit.catalog.api.publiccatalog;

import com.spacefit.catalog.application.model.CatalogColorCount;

import java.util.List;

/** Facetas disponíveis para montar os filtros públicos do catálogo. */
public record PublicCatalogFacetsResponse(List<PublicCategoryResponse> categories,
		List<PublicColorFacetResponse> colors) {

	/** Cor disponível e quantidade de produtos publicados que a oferecem. */
	public record PublicColorFacetResponse(String value, long productCount) {
		static PublicColorFacetResponse from(CatalogColorCount color) {
			return new PublicColorFacetResponse(color.value(), color.productCount());
		}
	}
}
