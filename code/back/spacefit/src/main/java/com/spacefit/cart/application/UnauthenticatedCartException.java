package com.spacefit.cart.application;

/** Indica que o caso de uso exige uma sessão de cliente autenticada. */
public final class UnauthenticatedCartException extends CartApplicationException {

	/** Cria a falha de sessão ausente. */
	public UnauthenticatedCartException() {
		super("An authenticated customer session is required");
	}
}
