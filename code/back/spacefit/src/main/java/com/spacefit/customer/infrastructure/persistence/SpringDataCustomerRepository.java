package com.spacefit.customer.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/**
 * Repositório Spring Data JPA package-private de {@link CustomerEntity}, base
 * técnica usada por {@code CustomerRepositoryAdapter} para implementar o
 * port {@code CustomerRepository}, incluindo busca administrativa dinâmica
 * via {@link JpaSpecificationExecutor}.
 */
interface SpringDataCustomerRepository extends JpaRepository<CustomerEntity, UUID>,
		JpaSpecificationExecutor<CustomerEntity> {

	/**
	 * Localiza um Customer pelo identificador externo do usuário.
	 *
	 * @param userId identificador externo único do usuário no Identity
	 * @return o Customer correspondente, se existir
	 */
	Optional<CustomerEntity> findByUserId(UUID userId);

	/**
	 * Localiza um Customer pelo identificador externo do usuário, adquirindo
	 * bloqueio pessimista de escrita, usado para serializar mutações
	 * concorrentes de perfil e de endereços.
	 *
	 * @param userId identificador externo único do usuário no Identity
	 * @return o Customer correspondente, se existir, já bloqueado
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from CustomerEntity c where c.userId = :userId")
	Optional<CustomerEntity> findByUserIdForUpdate(@Param("userId") UUID userId);
}
