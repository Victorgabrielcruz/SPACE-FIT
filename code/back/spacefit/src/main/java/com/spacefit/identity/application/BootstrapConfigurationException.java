package com.spacefit.identity.application;

/**
 * Exceção lançada quando a configuração fornecida para o processo de
 * bootstrap do primeiro usuário "owner" (proprietário) é inválida ou
 * incompleta (ex.: e-mail, senha ou id de correlação ausentes).
 * <p>
 * Como é um erro de configuração da aplicação (não do cliente da API),
 * costuma resultar em HTTP 500 (Internal Server Error) quando propagada até
 * a camada web.
 */
public final class BootstrapConfigurationException extends IdentityApplicationException {

	/**
	 * Cria a exceção com a mensagem descrevendo o problema de configuração.
	 *
	 * @param message descrição do motivo pelo qual a configuração de bootstrap
	 *                é inválida
	 */
	public BootstrapConfigurationException(String message) {
		super(message);
	}
}
