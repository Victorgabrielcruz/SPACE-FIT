package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.model.LabelPrintData;

import java.util.UUID;
import java.math.BigDecimal;

/**
 * Dados retornados pela API administrativa para impressão de uma etiqueta (label) de produto/variante,
 * reunindo as informações necessárias para gerar o layout impresso (código, código de barras, preço etc.).
 *
 * @param labelId identificador único da etiqueta
 * @param code código da etiqueta exibido na impressão
 * @param barcode código de barras associado à etiqueta/produto
 * @param productId identificador do produto ao qual a etiqueta pertence
 * @param productName nome do produto exibido na etiqueta
 * @param categoryId identificador da categoria do produto
 * @param categoryName nome da categoria do produto exibido na etiqueta
 * @param productVariantId identificador da variante do produto ao qual a etiqueta pertence
 * @param sku SKU (código interno) da variante do produto
 * @param color cor da variante do produto
 * @param size tamanho da variante do produto
 * @param variantBarcode código de barras específico da variante do produto
 * @param effectivePrice preço efetivo (considerando promoções, se aplicável) a ser exibido na etiqueta
 */
public record LabelPrintDataResponse(UUID labelId, String code, String barcode, UUID productId,
		String productName, UUID categoryId, String categoryName, UUID productVariantId,
		String sku, String color, String size, String variantBarcode, BigDecimal effectivePrice) {

	/**
	 * Cria uma resposta de impressão de etiqueta a partir dos dados de aplicação {@link LabelPrintData}.
	 *
	 * @param data dados de impressão de etiqueta obtidos da camada de aplicação
	 * @return instância de {@link LabelPrintDataResponse} correspondente
	 */
	static LabelPrintDataResponse from(LabelPrintData data) {
		return new LabelPrintDataResponse(data.labelId(), data.code(), data.barcode(), data.productId(),
				data.productName(), data.categoryId(), data.categoryName(), data.productVariantId(), data.sku(),
				data.color(), data.size(), data.variantBarcode(), data.effectivePrice());
	}
}
