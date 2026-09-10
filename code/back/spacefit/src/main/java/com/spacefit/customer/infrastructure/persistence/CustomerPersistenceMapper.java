package com.spacefit.customer.infrastructure.persistence;

import com.spacefit.customer.domain.address.Address;
import com.spacefit.customer.domain.address.PostalCode;
import com.spacefit.customer.domain.customer.Customer;
import com.spacefit.customer.domain.customer.PhoneNumber;

import java.util.List;

/**
 * Mapeador utilitário package-private responsável por converter entidades
 * JPA ({@link CustomerEntity}, {@link AddressEntity}) em objetos de domínio
 * ({@link Customer}, {@link Address}).
 *
 * <p>Não realiza a conversão inversa (domínio → entidade), que é feita
 * diretamente pelos construtores/{@code apply} das próprias entidades.</p>
 */
final class CustomerPersistenceMapper {

	private CustomerPersistenceMapper() {
	}

	/**
	 * Converte uma {@link CustomerEntity} persistida no agregado de domínio
	 * {@link Customer}, sem carregar seus endereços (que são resolvidos
	 * separadamente por {@code AddressRepository}).
	 *
	 * @param entity entidade JPA de origem
	 * @return o {@link Customer} de domínio reidratado
	 */
	static Customer toDomain(CustomerEntity entity) {
		return Customer.restore(entity.id(), entity.userId(), entity.fullName(),
				entity.phone() == null ? null : PhoneNumber.of(entity.phone()), entity.active(),
				entity.createdAt(), entity.updatedAt(), entity.version(), List.of());
	}

	/**
	 * Converte uma {@link AddressEntity} persistida no objeto de domínio
	 * {@link Address}.
	 *
	 * @param entity entidade JPA de origem
	 * @return o {@link Address} de domínio reidratado
	 */
	static Address toDomain(AddressEntity entity) {
		return Address.restore(entity.id(), entity.customerId(), entity.label(), entity.recipientName(),
				PostalCode.of(entity.postalCode()), entity.street(), entity.number(), entity.complement(),
				entity.neighborhood(), entity.city(), entity.state(), entity.country(), entity.primary(),
				entity.createdAt(), entity.updatedAt());
	}
}
