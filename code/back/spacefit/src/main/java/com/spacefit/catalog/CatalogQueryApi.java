package com.spacefit.catalog;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Contrato de leitura pública do módulo Catalog, consumido pelos módulos Cart, Order e
 * Reporting para consultar preços, disponibilidade, dados de produto/variante e estoque baixo,
 * sem acesso direto a entidades JPA ou repositories do Catalog.
 */
public interface CatalogQueryApi {

	/**
	 * Cota preço e disponibilidade das variantes solicitadas, sem expor custo unitário
	 * (contrato voltado a Cart e Order).
	 *
	 * @param items itens (variante e quantidade) a serem cotados
	 * @return cotações correspondentes aos itens informados
	 * @throws CatalogItemNotFoundException se alguma variante solicitada não for encontrada
	 */
	List<CatalogQuote> quoteVariants(Collection<CatalogItemRequest> items);

	/**
	 * Recupera a projeção de um produto do catálogo, incluindo suas variantes.
	 *
	 * @param productId identificador do produto
	 * @return snapshot imutável do produto solicitado
	 * @throws CatalogItemNotFoundException se o produto não for encontrado
	 */
	CatalogProductSnapshot getProduct(UUID productId);

	/**
	 * Localiza uma variante de produto a partir de seu SKU, código de barras ou label (etiqueta).
	 *
	 * @param skuBarcodeOrLabel SKU, código de barras ou label usada para localizar a variante
	 * @return snapshot imutável da variante encontrada
	 * @throws CatalogItemNotFoundException se nenhuma variante corresponder ao identificador informado
	 */
	CatalogVariantSnapshot findVariant(String skuBarcodeOrLabel);

	/**
	 * Lista as variantes cujo estoque disponível está abaixo do estoque mínimo configurado.
	 *
	 * @return snapshots de estoque das variantes em situação de estoque baixo
	 */
	List<CatalogStockSnapshot> lowStock();
}
