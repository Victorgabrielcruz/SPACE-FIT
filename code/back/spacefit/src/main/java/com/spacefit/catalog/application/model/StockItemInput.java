package com.spacefit.catalog.application.model;

import java.util.UUID;

/**
 * Item de estoque utilizado como entrada em comandos de reserva/movimentação, indicando a
 * variante afetada e a quantidade envolvida.
 *
 * @param productVariantId identificador da variante (SKU) afetada
 * @param quantity quantidade envolvida na operação
 */
public record StockItemInput(UUID productVariantId, long quantity) {}
