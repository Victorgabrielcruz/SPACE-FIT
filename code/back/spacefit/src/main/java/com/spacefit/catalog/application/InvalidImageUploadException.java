package com.spacefit.catalog.application;

/**
 * Exceção de aplicação lançada quando um upload de imagem de categoria ou produto é
 * rejeitado por {@link CatalogImageUploadValidator} (ausente, excede o tamanho máximo
 * permitido, ou não corresponde a um JPEG/PNG válido).
 */
public final class InvalidImageUploadException extends CatalogApplicationException {

	/**
	 * Cria a exceção com a mensagem explicando por que o upload foi rejeitado.
	 *
	 * @param message mensagem descritiva da violação de validação da imagem
	 */
	public InvalidImageUploadException(String message) {
		super(message);
	}
}
