package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.domain.stock.StockMovementType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

/**
 * Payload enviado pelo administrador para registrar uma movimentação de estoque (entrada, saída,
 * ajuste, etc.) de uma variante de produto.
 *
 * @param requestId identificador único da requisição, utilizado para garantir idempotência da movimentação
 * @param expectedUpdatedAt data/hora de última atualização esperada do estoque, utilizada para
 *                          controle de concorrência otimista
 * @param productVariantId identificador da variante do produto que sofrerá a movimentação de estoque
 * @param type tipo da movimentação de estoque (por exemplo, entrada ou saída)
 * @param quantity quantidade movimentada
 * @param referenceType tipo do documento/origem de referência da movimentação (por exemplo, pedido, compra)
 * @param referenceId identificador do documento/origem de referência da movimentação
 * @param reason motivo/justificativa da movimentação de estoque
 */
public record StockMovementRequest(
		@NotNull UUID requestId,
		@NotNull Instant expectedUpdatedAt,
		@NotNull UUID productVariantId,
		@NotNull StockMovementType type,
		@Positive long quantity,
		@Size(max = 40) String referenceType,
		UUID referenceId,
		@Size(max = 500) String reason) {}
