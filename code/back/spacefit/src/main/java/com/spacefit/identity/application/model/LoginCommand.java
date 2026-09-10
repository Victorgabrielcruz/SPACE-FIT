package com.spacefit.identity.application.model;

import java.util.Objects;
import java.util.UUID;

/**
 * Comando de entrada para o caso de uso de login, contendo as credenciais
 * informadas pelo usuário e o identificador de correlação da requisição.
 *
 * @param email         e-mail informado pelo usuário para autenticação
 * @param password      senha informada pelo usuário, encapsulada em
 *                      {@link PasswordInput} para permitir limpeza segura da
 *                      memória após o uso; não pode ser {@code null}
 * @param correlationId identificador de correlação usado para rastrear a
 *                      requisição de ponta a ponta; não pode ser {@code null}
 */
public record LoginCommand(String email, PasswordInput password, UUID correlationId) {

	/**
	 * Construtor compacto que garante que a senha e o id de correlação tenham
	 * sido informados.
	 *
	 * @throws NullPointerException se {@code password} ou {@code correlationId} forem {@code null}
	 */
	public LoginCommand {
		password = Objects.requireNonNull(password, "Password is required");
		correlationId = Objects.requireNonNull(correlationId, "Correlation id is required");
	}
}
