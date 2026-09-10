package com.spacefit.customer.api.selfservice;

import com.spacefit.customer.application.model.CustomerProfileView;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO de resposta self-service, retornado por {@link CustomerProfileController}
 * com o perfil comercial do cliente autenticado. Não expõe {@code userId}.
 *
 * @param id identificador do Customer
 * @param fullName nome completo do cliente
 * @param phone telefone normalizado, ou {@code null} se ausente
 * @param active indica se o Customer está ativo para checkout
 * @param createdAt instante de criação do Customer
 * @param updatedAt instante da última atualização do Customer
 * @param version versão de controle de optimistic locking
 */
public record CustomerProfileResponse(UUID id, String fullName, String phone, boolean active,
		Instant createdAt, Instant updatedAt, long version) {

	/**
	 * Converte a {@link CustomerProfileView} de aplicação neste DTO de resposta.
	 *
	 * @param view view de aplicação a converter
	 * @return o {@link CustomerProfileResponse} correspondente
	 */
	static CustomerProfileResponse from(CustomerProfileView view) {
		return new CustomerProfileResponse(view.id(), view.fullName(), view.phone(), view.active(),
				view.createdAt(), view.updatedAt(), view.version());
	}
}
