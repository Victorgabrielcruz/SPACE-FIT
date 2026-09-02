package com.spacefit.identity.application;

import com.spacefit.identity.application.model.RoleView;
import com.spacefit.identity.application.port.RoleRepository;
import com.spacefit.identity.domain.authorization.Actor;
import com.spacefit.identity.domain.authorization.PermissionCode;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RoleQueryService {

	private final RoleRepository roles;

	public RoleQueryService(RoleRepository roles) {
		this.roles = roles;
	}

	@Transactional(readOnly = true)
	@PreAuthorize("hasAuthority('USER_MANAGE')")
	public List<RoleView> list(Actor actor) {
		ActorAuthorization.require(actor, PermissionCode.USER_MANAGE);
		return roles.findAll().stream().map(RoleView::from).toList();
	}
}
