package com.spacefit.catalog.domain;

/**
 * Superclasse abstrata de todas as exceções de domínio do módulo de catálogo.
 * Serve como raiz comum para distinguir falhas de regra de negócio (validação,
 * conflito de estado) de erros técnicos inesperados na camada de infraestrutura.
 */
public abstract class CatalogDomainException extends RuntimeException {

	/**
	 * Cria a exceção de domínio com a mensagem descritiva do problema encontrado.
	 *
	 * @param message descrição do erro de domínio
	 */
	protected CatalogDomainException(String message) {
		super(message);
	}
}
