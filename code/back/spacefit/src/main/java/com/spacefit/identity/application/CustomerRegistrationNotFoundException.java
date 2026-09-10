package com.spacefit.identity.application;

/**
 * Exceção lançada quando uma solicitação de registro de cliente (customer)
 * não é encontrada, seja porque o id informado não corresponde a nenhum
 * usuário, seja porque o usuário encontrado não possui o papel CUSTOMER.
 * <p>
 * Normalmente resulta em uma resposta HTTP 404 (Not Found) na camada web.
 */
public class CustomerRegistrationNotFoundException extends IdentityApplicationException {

	/**
	 * Cria a exceção com a mensagem padrão indicando que o registro do cliente
	 * não foi encontrado.
	 */
	public CustomerRegistrationNotFoundException() {
		super("Customer registration was not found");
	}
}
