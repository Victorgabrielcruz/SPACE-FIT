package com.spacefit.customer.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

interface SpringDataCustomerRepository extends JpaRepository<CustomerEntity, UUID>,
		JpaSpecificationExecutor<CustomerEntity> {

	Optional<CustomerEntity> findByUserId(UUID userId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from CustomerEntity c where c.userId = :userId")
	Optional<CustomerEntity> findByUserIdForUpdate(@Param("userId") UUID userId);
}
