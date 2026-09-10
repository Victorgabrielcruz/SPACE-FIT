package com.spacefit.identity.application.model;

import com.spacefit.identity.domain.DomainValidationException;

import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Comando de entrada para o caso de uso {@link com.spacefit.identity.application.RegisterCustomerAccount},
 * contendo os dados informados pelo cliente durante o autoatendimento de
 * registro de conta.
 *
 * @param email         e-mail informado para o novo cadastro
 * @param password      senha escolhida, encapsulada em {@link PasswordInput};
 *                      não pode ser {@code null}
 * @param fullName      nome completo do cliente; deve conter entre 2 e 160
 *                      caracteres após remoção de espaços nas extremidades
 * @param phone         telefone de contato do cliente; opcional, mas quando
 *                      informado deve corresponder a um formato válido
 * @param correlationId identificador de correlação usado para rastrear a
 *                      requisição e o evento assíncrono publicado; não pode ser {@code null}
 */
public record RegisterCustomerCommand(String email, PasswordInput password, String fullName,
		String phone, UUID correlationId) {
	private static final Pattern PHONE = Pattern.compile("^[0-9+() .-]{8,30}$");

	/**
	 * Construtor compacto que valida e normaliza os campos obrigatórios e
	 * opcionais do comando.
	 *
	 * @throws NullPointerException     se {@code password} ou {@code correlationId} forem {@code null}
	 * @throws DomainValidationException se {@code fullName} estiver ausente/em
	 *                                    branco ou fora do intervalo de 2 a 160
	 *                                    caracteres, ou se {@code phone} for
	 *                                    informado em formato inválido
	 */
	public RegisterCustomerCommand {
		password = Objects.requireNonNull(password, "Password is required");
		correlationId = Objects.requireNonNull(correlationId, "Correlation id is required");
		if (fullName == null || fullName.isBlank()) {
			throw new DomainValidationException("Full name is required");
		}
		fullName = fullName.trim();
		if (fullName.length() < 2 || fullName.length() > 160) {
			throw new DomainValidationException("Full name must contain between 2 and 160 characters");
		}
		phone = phone == null || phone.isBlank() ? null : phone.trim();
		if (phone != null && !PHONE.matcher(phone).matches()) {
			throw new DomainValidationException("Phone must be a valid phone number");
		}
	}
}
