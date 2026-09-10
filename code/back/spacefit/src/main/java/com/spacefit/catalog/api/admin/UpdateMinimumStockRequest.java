package com.spacefit.catalog.api.admin;

import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

/**
 * Payload enviado pelo administrador para atualizar o estoque mínimo configurado para uma variante
 * de produto, utilizado como referência para alertas de reposição.
 *
 * @param minimumStock nova quantidade mínima de estoque desejada
 * @param expectedUpdatedAt data/hora de última atualização esperada do estoque, utilizada para
 *                          controle de concorrência otimista
 */
public record UpdateMinimumStockRequest(@PositiveOrZero long minimumStock,
		@NotNull Instant expectedUpdatedAt) {}
