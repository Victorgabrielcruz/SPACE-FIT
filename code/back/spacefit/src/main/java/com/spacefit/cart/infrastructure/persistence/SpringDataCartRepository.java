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

interface SpringDataCartRepository extends JpaRepository<CartEntity, UUID> {

	@EntityGraph(attributePaths = "items")
	Optional<CartEntity> findByCustomerIdAndStatus(UUID customerId, CartStatus status);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@EntityGraph(attributePaths = "items")
	@Query("select c from CartEntity c where c.customerId = :customerId and c.status = :status")
	Optional<CartEntity> findByCustomerIdAndStatusForUpdate(@Param("customerId") UUID customerId,
			@Param("status") CartStatus status);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@EntityGraph(attributePaths = "items")
	@Query("select distinct c from CartEntity c join c.items i where c.customerId = :customerId "
			+ "and c.status = :status and i.id = :itemId")
	Optional<CartEntity> findByCustomerIdAndStatusAndItemIdForUpdate(
			@Param("customerId") UUID customerId, @Param("status") CartStatus status,
			@Param("itemId") UUID itemId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@EntityGraph(attributePaths = "items")
	@Query("select c from CartEntity c where c.id = :id")
	Optional<CartEntity> findByIdForUpdate(@Param("id") UUID id);
}
