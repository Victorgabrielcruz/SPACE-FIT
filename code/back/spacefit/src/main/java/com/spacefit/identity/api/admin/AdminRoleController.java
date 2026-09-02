package com.spacefit.identity.api.admin;

import com.spacefit.identity.api.common.AuthenticatedActorFactory;
import com.spacefit.identity.application.RoleQueryService;
import com.spacefit.identity.application.model.AuthenticatedIdentity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/roles")
@PreAuthorize("hasAuthority('USER_MANAGE')")
public class AdminRoleController {

	private final RoleQueryService roles;

	public AdminRoleController(RoleQueryService roles) {
		this.roles = roles;
	}

	@GetMapping
	public List<RoleResponse> list(@AuthenticationPrincipal AuthenticatedIdentity identity) {
		return roles.list(AuthenticatedActorFactory.from(identity)).stream().map(RoleResponse::from).toList();
	}
}
