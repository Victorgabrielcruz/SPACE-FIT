package com.spacefit.catalog.domain.stock;

import com.spacefit.catalog.domain.DomainValidationException;
import com.spacefit.catalog.domain.TextValues;

import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/**
 * Referência externa associada a uma movimentação ou reserva de estoque
 * (por exemplo, um pedido de venda), composta por um tipo normalizado e um
 * identificador. Usada para rastrear a origem de operações que exigem
 * vínculo com outro agregado do sistema.
 *
 * @param type tipo normalizado da referência externa
 * @param id identificador da entidade referenciada
 */
public record StockReference(String type, UUID id) {
    public static StockReference cancellation(UUID id) { return new StockReference("CANCELLATION", id); }
    public static StockReference returnItem(UUID id) { return new StockReference("RETURN_ITEM", id); }
    public static StockReference exchange(UUID id) { return new StockReference("EXCHANGE", id); }

	/**
	 * Valida e normaliza os componentes da referência ao construir o record.
	 *
	 * @throws DomainValidationException se o tipo for inválido ou o id for nulo
	 */
	public StockReference {
		type = normalizeType(type);
		Objects.requireNonNull(id, "Stock reference id is required");
	}

	/**
	 * Normaliza o tipo de referência para letras maiúsculas e valida seu formato.
	 *
	 * @param value tipo de referência a normalizar
	 * @return o tipo normalizado
	 * @throws DomainValidationException se o valor for obrigatório ausente ou não
	 *         seguir o formato permitido
	 */
	public static String normalizeType(String value) {
		String normalized = TextValues.required(value, 40, "Stock reference type")
				.toUpperCase(Locale.ROOT);
		if (!normalized.matches("[A-Z][A-Z0-9_]*")) {
			throw new DomainValidationException("Stock reference type is invalid");
		}
		return normalized;
	}
}
