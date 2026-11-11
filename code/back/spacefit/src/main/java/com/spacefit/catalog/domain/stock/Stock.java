package com.spacefit.catalog.domain.stock;

import com.spacefit.catalog.domain.DomainValidationException;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Entidade de domínio que mantém o saldo de estoque de uma variante de produto,
 * controlando a quantidade física total ({@code quantity}), a quantidade
 * reservada ({@code reservedQuantity}) e o estoque mínimo desejado. A
 * quantidade disponível para venda é derivada ({@code quantity - reservedQuantity})
 * e nunca pode ficar negativa nem a reserva pode exceder a quantidade física.
 * Cada operação de negócio (entrada, saída, reserva, ajuste, venda) produz um
 * {@link StockMovement} imutável com os snapshots de antes/depois, preservando
 * um histórico auditável e append-only.
 */
public final class Stock {

	private final UUID id;
	private final UUID productVariantId;
	private long quantity;
	private long reservedQuantity;
	private long minimumStock;
	private Instant updatedAt;

	/**
	 * Constrói e valida o estado do estoque a partir de seus componentes.
	 *
	 * @param id identificador do registro de estoque
	 * @param productVariantId identificador da variante de produto associada
	 * @param quantity quantidade física total
	 * @param reservedQuantity quantidade atualmente reservada
	 * @param minimumStock estoque mínimo desejado
	 * @param updatedAt instante da última atualização
	 * @throws DomainValidationException se algum campo obrigatório for nulo ou o
	 *         estado (quantidade, reserva, mínimo) for inconsistente
	 */
	private Stock(UUID id, UUID productVariantId, long quantity, long reservedQuantity,
			long minimumStock, Instant updatedAt) {
		this.id = Objects.requireNonNull(id, "Stock id is required");
		this.productVariantId = Objects.requireNonNull(productVariantId, "Stock variant id is required");
		validateState(quantity, reservedQuantity, minimumStock);
		this.quantity = quantity;
		this.reservedQuantity = reservedQuantity;
		this.minimumStock = minimumStock;
		this.updatedAt = Objects.requireNonNull(updatedAt, "Stock update timestamp is required");
	}

	/**
	 * Cria um novo registro de estoque zerado para uma variante de produto.
	 *
	 * @param id identificador do novo registro de estoque
	 * @param productVariantId identificador da variante de produto associada
	 * @param now instante de criação
	 * @return o novo estoque, com quantidade, reserva e mínimo iguais a zero
	 */
	public static Stock create(UUID id, UUID productVariantId, Instant now) {
		return create(id, productVariantId, 0, now);
	}

	/**
	 * Cria o registro de estoque com o saldo físico informado no cadastro da variante.
	 *
	 * @param id identificador do novo registro
	 * @param productVariantId variante associada
	 * @param initialQuantity quantidade física inicial, maior ou igual a zero
	 * @param now instante de criação
	 * @return estoque inicial sem reservas e sem mínimo configurado
	 */
	public static Stock create(UUID id, UUID productVariantId, long initialQuantity, Instant now) {
		return new Stock(id, productVariantId, initialQuantity, 0, 0, now);
	}

	/**
	 * Reconstrói um registro de estoque existente a partir de dados persistidos,
	 * sem reaplicar regras de criação.
	 *
	 * @param id identificador do registro de estoque
	 * @param productVariantId identificador da variante de produto associada
	 * @param quantity quantidade física total
	 * @param reservedQuantity quantidade atualmente reservada
	 * @param minimumStock estoque mínimo desejado
	 * @param updatedAt instante da última atualização
	 * @return o estoque reconstruído
	 * @throws DomainValidationException se os dados persistidos forem inconsistentes
	 */
	public static Stock restore(UUID id, UUID productVariantId, long quantity,
			long reservedQuantity, long minimumStock, Instant updatedAt) {
		return new Stock(id, productVariantId, quantity, reservedQuantity, minimumStock, updatedAt);
	}

	/**
	 * Registra uma entrada administrativa de mercadoria, sem motivo informado.
	 *
	 * @param movementId identificador da movimentação a registrar
	 * @param amount quantidade a adicionar, deve ser positiva
	 * @param actorId identificador do ator responsável pela operação
	 * @param now instante da operação
	 * @return a movimentação de estoque registrada
	 * @throws DomainValidationException se a quantidade não for positiva ou o
	 *         estado resultante for inválido
	 */
	public StockMovement entry(UUID movementId, long amount, UUID actorId, Instant now) {
		return entry(movementId, amount, null, actorId, now);
	}

	/**
	 * Registra uma entrada administrativa de mercadoria, aumentando a
	 * quantidade física sem afetar a quantidade reservada.
	 *
	 * @param movementId identificador da movimentação a registrar
	 * @param amount quantidade a adicionar, deve ser positiva
	 * @param reason motivo da entrada, opcional
	 * @param actorId identificador do ator responsável pela operação
	 * @param now instante da operação
	 * @return a movimentação de estoque registrada
	 * @throws DomainValidationException se a quantidade não for positiva, o
	 *         instante retroceder ou o estado resultante for inválido
	 */
	public StockMovement entry(UUID movementId, long amount, String reason, UUID actorId, Instant now) {
		return change(movementId, StockMovementType.ENTRY, amount,
				add(quantity, amount), reservedQuantity, null, reason, actorId, now);
	}

	/**
	 * Registra a devolução de mercadoria vinculada a uma referência externa,
	 * aumentando a quantidade física sem afetar a reservada.
	 *
	 * @param movementId identificador da movimentação a registrar
	 * @param amount quantidade devolvida, deve ser positiva
	 * @param reference referência externa associada à devolução
	 * @param reason motivo da devolução
	 * @param actorId identificador do ator responsável pela operação
	 * @param now instante da operação
	 * @return a movimentação de estoque registrada
	 * @throws DomainValidationException se a referência for nula, a quantidade
	 *         não for positiva ou o estado resultante for inválido
	 */
	public StockMovement returnStock(UUID movementId, long amount, StockReference reference,
			String reason, UUID actorId, Instant now) {
		Objects.requireNonNull(reference, "Return reference is required");
		return change(movementId, StockMovementType.RETURN, amount,
				add(quantity, amount), reservedQuantity, reference, reason, actorId, now);
	}

	/**
	 * Registra a baixa de mercadoria por avaria/perda, reduzindo a quantidade
	 * física disponível.
	 *
	 * @param movementId identificador da movimentação a registrar
	 * @param amount quantidade avariada/perdida, deve ser positiva e disponível
	 * @param reason motivo da baixa
	 * @param actorId identificador do ator responsável pela operação
	 * @param now instante da operação
	 * @return a movimentação de estoque registrada
	 * @throws InsufficientStockException se a quantidade exceder a disponível
	 * @throws DomainValidationException se a quantidade não for positiva ou o
	 *         estado resultante for inválido
	 */
	public StockMovement recordDamage(UUID movementId, long amount, String reason,
			UUID actorId, Instant now) {
		requireAvailable(amount);
		return change(movementId, StockMovementType.DAMAGE, amount,
				quantity - amount, reservedQuantity, null, reason, actorId, now);
	}

	/**
	 * Registra uma saída manual de mercadoria (fora do fluxo de venda),
	 * reduzindo a quantidade física disponível.
	 *
	 * @param movementId identificador da movimentação a registrar
	 * @param amount quantidade a retirar, deve ser positiva e disponível
	 * @param reason motivo da saída
	 * @param actorId identificador do ator responsável pela operação
	 * @param now instante da operação
	 * @return a movimentação de estoque registrada
	 * @throws InsufficientStockException se a quantidade exceder a disponível
	 * @throws DomainValidationException se a quantidade não for positiva ou o
	 *         estado resultante for inválido
	 */
	public StockMovement manualExit(UUID movementId, long amount, String reason,
			UUID actorId, Instant now) {
		requireAvailable(amount);
		return change(movementId, StockMovementType.MANUAL_EXIT, amount,
				quantity - amount, reservedQuantity, null, reason, actorId, now);
	}

	/**
	 * Ajusta a quantidade física do estoque para um valor alvo, tipicamente
	 * usado em correções de inventário.
	 *
	 * @param movementId identificador da movimentação a registrar
	 * @param targetQuantity nova quantidade física desejada
	 * @param reason motivo do ajuste
	 * @param actorId identificador do ator responsável pela operação
	 * @param now instante da operação
	 * @return a movimentação de estoque registrada
	 * @throws DomainValidationException se o valor alvo for menor que a
	 *         quantidade reservada, o ajuste não alterar a quantidade atual, ou
	 *         o estado resultante for inválido
	 */
	public StockMovement adjust(UUID movementId, long targetQuantity, String reason,
			UUID actorId, Instant now) {
		if (targetQuantity < reservedQuantity) {
			throw new DomainValidationException("Adjusted quantity cannot be lower than reserved quantity");
		}
		long magnitude = absoluteDifference(quantity, targetQuantity);
		if (magnitude == 0) {
			throw new DomainValidationException("Stock adjustment cannot be a no-op");
		}
		return change(movementId, StockMovementType.ADJUSTMENT, magnitude,
				targetQuantity, reservedQuantity, null, reason, actorId, now);
	}

	/**
	 * Reserva unidades de estoque para uma referência externa, aumentando a
	 * quantidade reservada sem alterar a quantidade física.
	 *
	 * @param movementId identificador da movimentação a registrar
	 * @param amount quantidade a reservar, deve ser positiva e disponível
	 * @param reference referência externa associada à reserva
	 * @param actorId identificador do ator responsável pela operação
	 * @param now instante da operação
	 * @return a movimentação de estoque registrada
	 * @throws InsufficientStockException se a quantidade exceder a disponível
	 * @throws DomainValidationException se a referência for nula, a quantidade
	 *         não for positiva ou o estado resultante for inválido
	 */
	public StockMovement reserve(UUID movementId, long amount, StockReference reference,
			UUID actorId, Instant now) {
		Objects.requireNonNull(reference, "Reservation reference is required");
		requireAvailable(amount);
		return change(movementId, StockMovementType.RESERVATION, amount,
				quantity, add(reservedQuantity, amount), reference, null, actorId, now);
	}

	/**
	 * Libera uma reserva sem consumo, reduzindo a quantidade reservada sem
	 * alterar a quantidade física.
	 *
	 * @param movementId identificador da movimentação a registrar
	 * @param amount quantidade a liberar, deve ser positiva
	 * @param reference referência externa associada à reserva
	 * @param actorId identificador do ator responsável pela operação
	 * @param now instante da operação
	 * @return a movimentação de estoque registrada
	 * @throws DomainValidationException se a referência for nula, a quantidade
	 *         não for positiva, exceder a reservada, ou o estado resultante for inválido
	 */
	public StockMovement releaseReservation(UUID movementId, long amount, StockReference reference,
			UUID actorId, Instant now) {
		Objects.requireNonNull(reference, "Reservation reference is required");
		requirePositive(amount);
		if (amount > reservedQuantity) {
			throw new DomainValidationException("Cannot release more than the reserved quantity");
		}
		return change(movementId, StockMovementType.RESERVATION_RELEASE, amount,
				quantity, reservedQuantity - amount, reference, null, actorId, now);
	}

	/**
	 * Consome uma reserva existente por meio de uma venda online, reduzindo
	 * simultaneamente a quantidade física e a reservada.
	 *
	 * @param movementId identificador da movimentação a registrar
	 * @param amount quantidade a consumir, deve ser positiva
	 * @param reference referência externa associada à venda
	 * @param actorId identificador do ator responsável pela operação
	 * @param now instante da operação
	 * @return a movimentação de estoque registrada
	 * @throws DomainValidationException se a referência for nula, a quantidade
	 *         não for positiva, exceder a reservada, ou o estado resultante for inválido
	 */
	public StockMovement consumeReservation(UUID movementId, long amount, StockReference reference,
			UUID actorId, Instant now) {
		Objects.requireNonNull(reference, "Sale reference is required");
		requirePositive(amount);
		if (amount > reservedQuantity) {
			throw new DomainValidationException("Cannot consume more than the reserved quantity");
		}
		return change(movementId, StockMovementType.ONLINE_SALE, amount,
				quantity - amount, reservedQuantity - amount, reference, null, actorId, now);
	}

    /** Only the dedicated compensation boundary may supply an authorized original sale/cause. */
    public StockMovement reverseOnlineSale(UUID movementId, StockMovement original,
            StockReference cause, UUID actorId, Instant now) {
        if (original.type()!=StockMovementType.ONLINE_SALE
                || !productVariantId.equals(original.productVariantId())) {
            throw new DomainValidationException("Matching original online sale required");
        }
        requireMutationTime(now);
        long after;
        try { after=Math.addExact(quantity,original.quantity()); }
        catch (ArithmeticException failure) { throw new DomainValidationException("Stock quantity overflow"); }
        validateState(after,reservedQuantity,minimumStock);
        var movement=StockMovement.causal(movementId,productVariantId,StockMovementType.ONLINE_SALE_REVERSAL,
                original.quantity(),quantity,after,reservedQuantity,reservedQuantity,cause,
                original.id(),null,actorId,now);
        quantity=after;updatedAt=now;
        return movement;
    }

	/**
	 * Registra uma venda no balcão sem reserva prévia, reduzindo apenas a
	 * quantidade física disponível.
	 *
	 * @param movementId identificador da movimentação a registrar
	 * @param amount quantidade vendida, deve ser positiva e disponível
	 * @param reference referência externa associada à venda
	 * @param actorId identificador do ator responsável pela operação
	 * @param now instante da operação
	 * @return a movimentação de estoque registrada
	 * @throws InsufficientStockException se a quantidade exceder a disponível
	 * @throws DomainValidationException se a referência for nula, a quantidade
	 *         não for positiva ou o estado resultante for inválido
	 */
	public StockMovement consumeCounterSale(UUID movementId, long amount, StockReference reference,
			UUID actorId, Instant now) {
		Objects.requireNonNull(reference, "Counter sale reference is required");
		requireAvailable(amount);
		return change(movementId, StockMovementType.COUNTER_SALE, amount,
				quantity - amount, reservedQuantity, reference, null, actorId, now);
	}

	/**
	 * Atualiza o estoque mínimo desejado para esta variante de produto.
	 *
	 * @param minimumStock novo estoque mínimo, não pode ser negativo
	 * @param now instante da atualização
	 * @throws DomainValidationException se o valor for negativo ou o instante retroceder
	 */
	public void updateMinimumStock(long minimumStock, Instant now) {
		if (minimumStock < 0) {
			throw new DomainValidationException("Minimum stock cannot be negative");
		}
		if (this.minimumStock != minimumStock) {
			requireMutationTime(now);
			this.minimumStock = minimumStock;
			this.updatedAt = now;
		}
	}

	/**
	 * Aplica uma alteração de estado ao estoque e registra a movimentação
	 * correspondente, validando o novo estado antes de efetivá-lo.
	 *
	 * @param movementId identificador da movimentação a registrar
	 * @param type tipo da movimentação
	 * @param amount quantidade movimentada
	 * @param newQuantity nova quantidade física após a operação
	 * @param newReserved nova quantidade reservada após a operação
	 * @param reference referência externa associada, se houver
	 * @param reason motivo da movimentação, se houver
	 * @param actorId identificador do ator responsável pela operação
	 * @param now instante da operação
	 * @return a movimentação de estoque registrada
	 * @throws DomainValidationException se a quantidade não for positiva, o
	 *         instante retroceder ou o novo estado for inválido
	 */
	private StockMovement change(UUID movementId, StockMovementType type, long amount,
			long newQuantity, long newReserved, StockReference reference, String reason,
			UUID actorId, Instant now) {
		requirePositive(amount);
		requireMutationTime(now);
		validateState(newQuantity, newReserved, minimumStock);
		StockMovement movement = StockMovement.record(movementId, productVariantId, type, amount,
				quantity, newQuantity, reservedQuantity, newReserved,
				reference == null ? null : reference.type(), reference == null ? null : reference.id(),
				reason, actorId, now);
		quantity = newQuantity;
		reservedQuantity = newReserved;
		updatedAt = now;
		return movement;
	}

	/** Garante que a quantidade solicitada é positiva e não excede a quantidade disponível. */
	private void requireAvailable(long amount) {
		requirePositive(amount);
		if (amount > availableQuantity()) {
			throw new InsufficientStockException();
		}
	}

	/** Garante que a quantidade informada é estritamente positiva. */
	private static void requirePositive(long amount) {
		if (amount <= 0) {
			throw new DomainValidationException("Stock amount must be positive");
		}
	}

	/** Garante que o instante informado não retrocede em relação à última atualização do estoque. */
	private void requireMutationTime(Instant now) {
		Objects.requireNonNull(now, "Current timestamp is required");
		if (now.isBefore(updatedAt)) {
			throw new DomainValidationException("Stock update timestamp cannot move backwards");
		}
	}

	/** Soma duas quantidades de forma segura, validando overflow e sinal do incremento. */
	private static long add(long current, long amount) {
		requirePositive(amount);
		try {
			return Math.addExact(current, amount);
		} catch (ArithmeticException exception) {
			throw new DomainValidationException("Stock quantity exceeds the supported range");
		}
	}

	/** Calcula a diferença absoluta entre duas quantidades, validando que a nova não é negativa. */
	private static long absoluteDifference(long first, long second) {
		if (second < 0) {
			throw new DomainValidationException("Stock quantity cannot be negative");
		}
		return first >= second ? first - second : second - first;
	}

	/** Valida que a tripla (quantidade física, reservada, mínimo) representa um estado de estoque coerente. */
	private static void validateState(long quantity, long reservedQuantity, long minimumStock) {
		if (quantity < 0 || reservedQuantity < 0 || minimumStock < 0 || reservedQuantity > quantity) {
			throw new DomainValidationException("Stock state is invalid");
		}
	}

	/** Retorna o identificador do registro de estoque. */
	public UUID id() { return id; }
	/** Retorna o identificador da variante de produto associada. */
	public UUID productVariantId() { return productVariantId; }
	/** Retorna a quantidade física total em estoque. */
	public long quantity() { return quantity; }
	/** Retorna a quantidade atualmente reservada. */
	public long reservedQuantity() { return reservedQuantity; }
	/** Retorna o estoque mínimo desejado. */
	public long minimumStock() { return minimumStock; }
	/** Retorna a quantidade disponível para venda ({@code quantity - reservedQuantity}). */
	public long availableQuantity() { return quantity - reservedQuantity; }
	/** Retorna se o estoque está abaixo ou igual ao mínimo desejado. */
	public boolean lowStock() { return availableQuantity() <= minimumStock; }
	/** Retorna o instante da última atualização do estoque. */
	public Instant updatedAt() { return updatedAt; }
}
