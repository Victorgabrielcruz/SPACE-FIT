package com.spacefit.customer.domain;

/**
 * Superclasse abstrata de todas as exceções de domínio do módulo Customer.
 *
 * <p>Serve como raiz comum para invariantes violadas em {@code domain.customer} e
 * {@code domain.address}, permitindo que a camada de aplicação e o
 * {@code CustomerExceptionHandler} tratem falhas de negócio de forma unificada,
 * sem depender de detalhes de infraestrutura ou de framework.</p>
 */
public abstract class CustomerDomainException extends RuntimeException {

	/**
	 * Constrói a exceção com a mensagem técnica que descreve a regra violada.
	 *
	 * @param message descrição da violação de invariante de domínio
	 */
	protected CustomerDomainException(String message) {
		super(message);
	}
}
