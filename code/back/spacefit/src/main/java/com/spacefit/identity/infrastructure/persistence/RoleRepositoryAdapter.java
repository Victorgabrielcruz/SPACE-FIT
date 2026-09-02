package com.spacefit.identity.infrastructure.persistence;

import com.spacefit.identity.application.port.RoleRepository;
import com.spacefit.identity.domain.authorization.Role;
import com.spacefit.identity.domain.authorization.RoleCode;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Repository
final class RoleRepositoryAdapter implements RoleRepository {

	private final SpringDataRoleRepository roles;

	RoleRepositoryAdapter(SpringDataRoleRepository roles) {
		this.roles = roles;
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<Role> findByCode(RoleCode code) {
		return roles.findByCode(code).map(IdentityPersistenceMapper::toDomain);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Role> findAll() {
		return roles.findAllByOrderByCodeAsc().stream().map(IdentityPersistenceMapper::toDomain).toList();
	}

	@Override
	@Transactional(readOnly = true)
	public Set<Role> findAllByCode(Set<RoleCode> codes) {
		return roles.findAllByCodeIn(codes).stream().map(IdentityPersistenceMapper::toDomain)
				.collect(Collectors.toCollection(LinkedHashSet::new));
	}
}
