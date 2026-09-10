package com.spacefit.customer.domain.address;

import com.spacefit.customer.domain.CustomerDomainException;

/**
 * Exceção lançada quando um endereço é associado ou manipulado por um
 * Customer diferente do seu proprietário (regra 4: "Endereço pertence a um
 * único Customer"; regra 5: "Customer só acessa seus próprios endereços").
 *
 * <p>É traduzida no self-service, pelo {@code CustomerExceptionHandler}, para
 * {@code 404 NOT_FOUND} com o código {@code ADDRESS_NOT_FOUND}, de modo que um
 * endereço de outro cliente não seja distinguível de um endereço inexistente
 * (proteção contra IDOR).</p>
 */
public final class AddressOwnershipException extends CustomerDomainException {

	/** Constrói a exceção com a mensagem padrão de violação de ownership de endereço. */
	public AddressOwnershipException() {
		super("Address does not belong to the customer");
	}
}
