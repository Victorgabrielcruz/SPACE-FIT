package com.spacefit.customer.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repositório Spring Data JPA package-private de {@link AddressEntity}, base
 * técnica usada por {@code AddressRepositoryAdapter} para implementar o port
 * {@code AddressRepository}.
 */
interface SpringDataAddressRepository extends JpaRepository<AddressEntity, UUID> {

	/**
	 * Lista todos os endereços de um Customer, ordenados por data de criação
	 * e, em seguida, por identificador.
	 *
	 * @param customerId identificador do Customer proprietário
	 * @return os endereços encontrados, em ordem determinística
	 */
	List<AddressEntity> findAllByCustomerIdOrderByCreatedAtAscIdAsc(UUID customerId);

	/**
	 * Localiza um endereço específico de um Customer.
	 *
	 * @param customerId identificador do Customer proprietário esperado
	 * @param id identificador do endereço procurado
	 * @return o endereço correspondente, se existir
	 */
	Optional<AddressEntity> findByCustomerIdAndId(UUID customerId, UUID id);

	/**
	 * Remove um endereço específico de um Customer.
	 *
	 * @param customerId identificador do Customer proprietário esperado
	 * @param id identificador do endereço a remover
	 * @return a quantidade de registros removidos (0 ou 1)
	 */
	long deleteByCustomerIdAndId(UUID customerId, UUID id);

	/**
	 * Limpa o marcador de endereço principal de todos os endereços de um
	 * Customer, primeira fase da atualização em duas etapas que evita
	 * violação transitória do índice único parcial de endereço principal.
	 *
	 * @param customerId identificador do Customer cujos endereços serão
	 *     despromovidos
	 * @return a quantidade de registros atualizados
	 */
	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query("update AddressEntity a set a.primary = false where a.customerId = :customerId and a.primary = true")
	int clearPrimary(@Param("customerId") UUID customerId);
}
