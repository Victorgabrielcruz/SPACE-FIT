package com.spacefit.catalog.application;

/**
 * Superclasse abstrata para as exceções não verificadas lançadas pela camada de aplicação
 * do módulo {@code catalog}. Representa falhas de regras de caso de uso (por exemplo, recurso
 * não encontrado, valor duplicado ou upload de imagem inválido) que os controllers admin
 * traduzem para respostas HTTP apropriadas.
 */
public abstract class CatalogApplicationException extends RuntimeException {

	/**
	 * Cria a exceção de aplicação com a mensagem descritiva do erro.
	 *
	 * @param message mensagem explicando a falha de aplicação ocorrida
	 */
	protected CatalogApplicationException(String message) {
		super(message);
	}
}
