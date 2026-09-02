package com.spacefit.identity.application.port;

import com.spacefit.identity.domain.authorization.Role;
import com.spacefit.identity.domain.authorization.RoleCode;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface RoleRepository {

	Optional<Role> findByCode(RoleCode code);

	List<Role> findAll();

	Set<Role> findAllByCode(Set<RoleCode> codes);
}
