package com.spacefit.customer.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface SpringDataAddressRepository extends JpaRepository<AddressEntity, UUID> {

	List<AddressEntity> findAllByCustomerIdOrderByCreatedAtAscIdAsc(UUID customerId);

	Optional<AddressEntity> findByCustomerIdAndId(UUID customerId, UUID id);

	long deleteByCustomerIdAndId(UUID customerId, UUID id);

	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query("update AddressEntity a set a.primary = false where a.customerId = :customerId and a.primary = true")
	int clearPrimary(@Param("customerId") UUID customerId);
}
