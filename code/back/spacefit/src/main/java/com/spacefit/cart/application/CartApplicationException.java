package com.spacefit.cart.application;

/** Raiz das falhas produzidas pela orquestração dos casos de uso do Cart. */
public abstract class CartApplicationException extends RuntimeException {

	/** @param message descrição da falha */
	protected CartApplicationException(String message) {
		super(message);
	}

	/**
	 * @param message descrição da falha
	 * @param cause causa técnica preservada para diagnóstico
	 */
	protected CartApplicationException(String message, Throwable cause) {
		super(message, cause);
	}
}
