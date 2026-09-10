package com.spacefit.catalog.application.model;

/**
 * View de leitura com o resumo agregado do inventário, utilizada em painéis administrativos
 * para exibir indicadores gerais de estoque sem a necessidade de carregar todos os itens.
 *
 * @param physicalQuantity soma da quantidade física em estoque de todas as variantes
 * @param reservedQuantity soma da quantidade reservada (pedidos em processamento) de todas as variantes
 * @param totalVariants quantidade total de variantes com registro de estoque
 * @param lowStockVariants quantidade de variantes abaixo do limiar mínimo de estoque
 * @param outOfStockVariants quantidade de variantes sem estoque disponível para venda
 */
public record InventorySummaryView(long physicalQuantity, long reservedQuantity, long totalVariants,
		long lowStockVariants, long outOfStockVariants) {}
