package com.spacefit.customer.application.model;

import com.spacefit.customer.domain.customer.Customer;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO de leitura da camada de aplicação representando o perfil comercial
 * completo do cliente autenticado, retornado pelos casos de uso self-service
 * de perfil. Não inclui {@code userId} nem dados de endereço.
 *
 * @param id identificador do Customer
 * @param fullName nome completo do cliente
 * @param phone telefone normalizado, ou {@code null} se ausente
 * @param active indica se o Customer está ativo para checkout
 * @param createdAt instante de criação do Customer
 * @param updatedAt instante da última atualização do Customer
 * @param version versão de controle de optimistic locking
 */
public record CustomerProfileView(UUID id, String fullName, String phone, boolean active,
		Instant createdAt, Instant updatedAt, long version) {

	/**
	 * Converte um {@link Customer} de domínio nesta view de perfil.
	 *
	 * @param customer cliente de domínio a converter
	 * @return a {@link CustomerProfileView} correspondente
	 */
	public static CustomerProfileView from(Customer customer) {
		return new CustomerProfileView(customer.id(), customer.fullName(),
				customer.phone() == null ? null : customer.phone().value(), customer.active(),
				customer.createdAt(), customer.updatedAt(), customer.version());
	}
}
