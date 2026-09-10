package com.spacefit.customer.domain;

/**
 * Exceção lançada quando um valor ou estado fornecido viola uma invariante de
 * domínio do Customer ou do Address (por exemplo, nome fora do intervalo
 * permitido, CEP com formato inválido ou tentativa de manter mais de um
 * endereço principal).
 *
 * <p>É mapeada pelo {@code CustomerExceptionHandler} para {@code 400 BAD_REQUEST}
 * com o código de erro {@code VALIDATION_ERROR}.</p>
 */
public final class DomainValidationException extends CustomerDomainException {

	/**
	 * Constrói a exceção com a descrição da regra de domínio violada.
	 *
	 * @param message mensagem explicando a invariante infringida
	 */
	public DomainValidationException(String message) {
		super(message);
	}
}
