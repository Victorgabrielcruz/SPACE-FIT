package com.spacefit.catalog.application.model;

import com.spacefit.catalog.domain.stock.StockMovementType;

import java.time.Instant;
import java.util.UUID;

/**
 * Critério de busca para consulta paginada do histórico de movimentações de estoque.
 *
 * @param variantId identificador da variante (SKU) para filtrar as movimentações, ou {@code null} para todas
 * @param type tipo de movimentação a filtrar (entrada, saída, reserva, etc.), ou {@code null} para todos
 * @param referenceType tipo do documento de referência que originou a movimentação (ex.: pedido, ajuste manual)
 * @param referenceId identificador do documento de referência que originou a movimentação
 * @param from instante inicial (inclusive) do período a filtrar
 * @param to instante final (inclusive) do período a filtrar
 */
public record MovementSearchCriteria(UUID variantId, StockMovementType type,
		String referenceType, UUID referenceId, Instant from, Instant to) {}
