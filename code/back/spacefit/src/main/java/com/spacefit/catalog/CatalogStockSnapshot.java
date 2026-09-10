package com.spacefit.catalog;

import java.util.UUID;

/**
 * Projeção do estoque atual de uma variante de produto, usada pelo módulo Reporting; nenhuma
 * capacidade de mutação de estoque é exposta por este snapshot.
 *
 * @param productVariantId identificador da variante de produto
 * @param quantity quantidade total em estoque
 * @param reservedQuantity quantidade atualmente reservada
 * @param availableQuantity quantidade disponível para venda (quantidade menos quantidade reservada)
 * @param minimumStock quantidade mínima de estoque configurada para a variante
 * @param lowStock indica se a quantidade disponível está abaixo do estoque mínimo
 */
public record CatalogStockSnapshot(UUID productVariantId, long quantity, long reservedQuantity,
		long availableQuantity, long minimumStock, boolean lowStock) {}
