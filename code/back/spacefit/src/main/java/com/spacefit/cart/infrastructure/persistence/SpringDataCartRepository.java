package com.spacefit.cart.infrastructure.persistence;

import com.spacefit.cart.domain.cart.CartStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/** Repositório Spring Data interno que executa consultas e bloqueios JPA. */
interface SpringDataCartRepository extends JpaRepository<CartEntity, UUID> {

	/** @return carrinho no estado informado com os itens carregados */
	@EntityGraph(attributePaths = "items")
	Optional<CartEntity> findByCustomerIdAndStatus(UUID customerId, CartStatus status);

	/** @return carrinho do cliente bloqueado pessimisticamente, se existir */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from CartEntity c where c.customerId = :customerId and c.status = :status")
	Optional<CartEntity> findByCustomerIdAndStatusForUpdate(@Param("customerId") UUID customerId,
			@Param("status") CartStatus status);

	/** @return carrinho do cliente que contém o item, bloqueado para escrita */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select distinct c from CartEntity c join c.items i where c.customerId = :customerId "
			+ "and c.status = :status and i.id = :itemId")
	Optional<CartEntity> findByCustomerIdAndStatusAndItemIdForUpdate(
			@Param("customerId") UUID customerId, @Param("status") CartStatus status,
			@Param("itemId") UUID itemId);

	/** @return carrinho identificado e pertencente ao cliente, bloqueado para escrita */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from CartEntity c where c.id = :id and c.customerId = :customerId")
	Optional<CartEntity> findByIdAndCustomerIdForUpdate(@Param("id") UUID id,
			@Param("customerId") UUID customerId);
}
