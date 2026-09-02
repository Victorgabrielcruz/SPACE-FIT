package com.spacefit.identity.infrastructure.persistence;

import com.spacefit.identity.domain.authorization.RoleCode;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

interface SpringDataUserRepository extends JpaRepository<UserEntity, UUID>, JpaSpecificationExecutor<UserEntity> {

	@EntityGraph(attributePaths = {"roles", "roles.permissions"})
	Optional<UserEntity> findByEmail(String email);

	@EntityGraph(attributePaths = {"roles", "roles.permissions"})
	@Query("select u from UserEntity u where u.id = :id")
	Optional<UserEntity> findWithAuthoritiesById(@Param("id") UUID id);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@EntityGraph(attributePaths = {"roles", "roles.permissions"})
	@Query("select distinct u from UserEntity u join u.roles r "
			+ "where u.active = true and r.code = :roleCode")
	List<UserEntity> lockActiveUsersByRole(@Param("roleCode") RoleCode roleCode);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@EntityGraph(attributePaths = {"roles", "roles.permissions"})
	@Query("select distinct u from UserEntity u join u.roles r "
			+ "where u.active = true and r.code = :roleCode and u.id <> :excludedUserId")
	List<UserEntity> lockActiveUsersByRoleExcluding(@Param("roleCode") RoleCode roleCode,
			@Param("excludedUserId") UUID excludedUserId);
}
