package com.spacefit.catalog;

import java.util.List;
import java.util.UUID;

/**
 * Projeção imutável de um produto do catálogo, exposta a consumidores síncronos de outros
 * módulos (Cart, Order, Reporting) sem revelar a entidade JPA ou estado de persistência interno.
 *
 * @param id identificador do produto
 * @param categoryId identificador da categoria à qual o produto pertence
 * @param name nome do produto
 * @param brand marca do produto
 * @param active indica se o produto está ativo e disponível para operações do catálogo
 * @param variants lista imutável das variantes do produto
 */
public record CatalogProductSnapshot(UUID id, UUID categoryId, String name, String brand,
		boolean active, List<CatalogVariantSnapshot> variants) {

	/**
	 * Garante que a lista de variantes seja imutável, protegendo o snapshot de alterações
	 * externas após a criação.
	 */
	public CatalogProductSnapshot {
		variants = List.copyOf(variants);
	}
}
