package com.spacefit.catalog.domain.stock;

/**
 * Tipos de movimentação de estoque suportados pelo domínio. Cada tipo representa
 * uma operação de negócio distinta e determina como a quantidade física
 * ({@code quantity}) e a quantidade reservada ({@code reservedQuantity}) de um
 * {@link Stock} são afetadas, sendo usado para validar a semântica de cada
 * {@link StockMovement} registrado (append-only).
 */
public enum StockMovementType {
	/** Entrada administrativa de mercadoria: aumenta a quantidade física, sem afetar reservas. */
	ENTRY,
	/** Venda online que consome uma reserva existente: reduz a quantidade física e a reservada. */
	ONLINE_SALE,
    /** Reversal of the original online sale after authorized pre-shipment cancellation. */
    ONLINE_SALE_REVERSAL,
    /** Consumes the replacement reservation when an authorized Exchange ships. */
    EXCHANGE_FULFILLMENT,
	/** Venda no balcão sem reserva prévia: reduz apenas a quantidade física disponível. */
	COUNTER_SALE,
	/** Devolução de mercadoria vinculada a uma referência externa: aumenta a quantidade física. */
	RETURN,
	/** Saída manual de mercadoria (fora de venda): reduz a quantidade física. */
	MANUAL_EXIT,
	/** Baixa por avaria/perda de mercadoria: reduz a quantidade física. */
	DAMAGE,
	/** Ajuste de inventário para corrigir a quantidade física, sem alterar a reservada. */
	ADJUSTMENT,
	/** Reserva de unidades para uma referência externa: aumenta a quantidade reservada, sem afetar a física. */
	RESERVATION,
	/** Liberação de uma reserva sem consumo: reduz a quantidade reservada, sem afetar a física. */
    RESERVATION_RELEASE;

    public boolean isProtectedEffect() {
        return this == RETURN || this == ONLINE_SALE_REVERSAL || this == EXCHANGE_FULFILLMENT;
    }
}
