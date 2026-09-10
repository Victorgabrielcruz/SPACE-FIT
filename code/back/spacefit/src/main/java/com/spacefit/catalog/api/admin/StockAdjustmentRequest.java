package com.spacefit.catalog.api.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

/**
 * Payload enviado pelo administrador para ajustar manualmente o estoque de uma variante de produto,
 * definindo diretamente a quantidade final desejada (em vez de aplicar uma movimentação incremental).
 *
 * @param requestId identificador único da requisição, utilizado para garantir idempotência do ajuste
 * @param expectedUpdatedAt data/hora de última atualização esperada do estoque, utilizada para
 *                          controle de concorrência otimista
 * @param productVariantId identificador da variante do produto cujo estoque será ajustado
 * @param targetQuantity quantidade final de estoque desejada após o ajuste
 * @param reason motivo/justificativa do ajuste de estoque
 */
public record StockAdjustmentRequest(@NotNull UUID requestId, @NotNull Instant expectedUpdatedAt,
		@NotNull UUID productVariantId,
		@PositiveOrZero long targetQuantity,
		@NotBlank @Size(max = 500) String reason) {}
