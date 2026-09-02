package com.spacefit.identity.infrastructure.persistence;

import com.spacefit.identity.domain.authorization.RoleCode;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

interface SpringDataRoleRepository extends JpaRepository<RoleEntity, UUID> {

	@EntityGraph(attributePaths = "permissions")
	Optional<RoleEntity> findByCode(RoleCode code);

	@EntityGraph(attributePaths = "permissions")
	List<RoleEntity> findAllByOrderByCodeAsc();

	@EntityGraph(attributePaths = "permissions")
	List<RoleEntity> findAllByCodeIn(Set<RoleCode> codes);
}
