package com.spacefit.catalog.domain;

/**
 * Exceção lançada quando um valor ou estado informado viola uma invariante de
 * domínio simples (campo obrigatório, formato inválido, limite de tamanho,
 * timestamp incoerente, etc.), sem caracterizar um conflito entre entidades.
 */
public final class DomainValidationException extends CatalogDomainException {

	/**
	 * Cria a exceção de validação com a mensagem descritiva da regra violada.
	 *
	 * @param message descrição da violação de validação
	 */
	public DomainValidationException(String message) {
		super(message);
	}
}
