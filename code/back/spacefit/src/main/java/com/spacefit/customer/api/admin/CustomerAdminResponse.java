package com.spacefit.customer.api.admin;

import com.spacefit.customer.application.model.CustomerAdminView;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO de resposta administrativa, retornado pelo {@link AdminCustomerController}
 * com o detalhe operacional mínimo de um cliente. Não expõe senha, hash,
 * roles, permissions, sessão, token ou credenciais.
 *
 * @param id identificador do Customer
 * @param userId identificador externo único do usuário no Identity
 * @param fullName nome completo do cliente
 * @param phone telefone normalizado, ou {@code null} se ausente
 * @param active indica se o Customer está ativo para checkout
 * @param createdAt instante de criação do Customer
 * @param updatedAt instante da última atualização do Customer
 * @param version versão de controle de optimistic locking
 */
public record CustomerAdminResponse(UUID id, UUID userId, String fullName, String phone, boolean active,
		Instant createdAt, Instant updatedAt, long version) {

	/**
	 * Converte a {@link CustomerAdminView} de aplicação neste DTO de resposta.
	 *
	 * @param view view de aplicação a converter
	 * @return o {@link CustomerAdminResponse} correspondente
	 */
	static CustomerAdminResponse from(CustomerAdminView view) {
		return new CustomerAdminResponse(view.id(), view.userId(), view.fullName(), view.phone(), view.active(),
				view.createdAt(), view.updatedAt(), view.version());
	}
}
