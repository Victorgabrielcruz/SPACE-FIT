package com.spacefit.customer.application.model;

import com.spacefit.customer.domain.customer.Customer;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO de leitura da camada de aplicação representando o detalhe operacional
 * mínimo de um Customer, usado exclusivamente pelos casos de uso
 * administrativos ({@link com.spacefit.customer.application.CustomerAdminService}).
 * Não inclui dados de endereço.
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
public record CustomerAdminView(UUID id, UUID userId, String fullName, String phone, boolean active,
		Instant createdAt, Instant updatedAt, long version) {

	/**
	 * Converte um {@link Customer} de domínio nesta view administrativa.
	 *
	 * @param customer cliente de domínio a converter
	 * @return a {@link CustomerAdminView} correspondente
	 */
	public static CustomerAdminView from(Customer customer) {
		return new CustomerAdminView(customer.id(), customer.userId(), customer.fullName(),
				customer.phone() == null ? null : customer.phone().value(), customer.active(),
				customer.createdAt(), customer.updatedAt(), customer.version());
	}
}
