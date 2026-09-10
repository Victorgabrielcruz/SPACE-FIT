package com.spacefit.customer.domain.customer;

import com.spacefit.customer.domain.CustomerDomainException;

/**
 * Exceção lançada quando um Customer inativo tenta realizar checkout
 * (regra 3 do domínio: "Customer inativo não realiza checkout").
 *
 * <p>É mapeada pelo {@code CustomerExceptionHandler} para {@code 409 CONFLICT}
 * com o código de erro {@code CUSTOMER_INACTIVE}.</p>
 */
public final class InactiveCustomerException extends CustomerDomainException {

	/** Constrói a exceção com a mensagem padrão de cliente inativo para checkout. */
	public InactiveCustomerException() {
		super("Inactive customer cannot perform checkout");
	}
}
