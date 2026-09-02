package com.spacefit.identity.api.admin;

import com.spacefit.identity.api.common.AuthenticatedActorFactory;
import com.spacefit.identity.api.common.CorrelationIdResolver;
import com.spacefit.identity.api.common.PageResponse;
import com.spacefit.identity.application.UserManagementService;
import com.spacefit.identity.application.model.AuthenticatedIdentity;
import com.spacefit.identity.application.model.PageRequest;
import com.spacefit.identity.application.model.UserSearchCriteria;
import com.spacefit.identity.domain.authorization.Actor;
import com.spacefit.identity.domain.authorization.RoleCode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/admin/users")
@PreAuthorize("hasAuthority('USER_MANAGE')")
public class AdminUserController {

	private final UserManagementService users;
	private final CorrelationIdResolver correlationIds;

	public AdminUserController(UserManagementService users, CorrelationIdResolver correlationIds) {
		this.users = users;
		this.correlationIds = correlationIds;
	}

	@GetMapping
	public PageResponse<UserAdminResponse> list(@AuthenticationPrincipal AuthenticatedIdentity identity,
			@RequestParam(required = false) String email,
			@RequestParam(required = false) Boolean active,
			@RequestParam(required = false) RoleCode role,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		Actor actor = AuthenticatedActorFactory.from(identity);
		return PageResponse.from(users.list(actor, new UserSearchCriteria(email, active, role),
				new PageRequest(page, size)), UserAdminResponse::from);
	}

	@GetMapping("/{userId}")
	public UserAdminResponse get(@AuthenticationPrincipal AuthenticatedIdentity identity,
			@PathVariable UUID userId) {
		return UserAdminResponse.from(users.get(AuthenticatedActorFactory.from(identity), userId));
	}

	@PatchMapping("/{userId}/status")
	public ResponseEntity<UserAdminResponse> updateStatus(@AuthenticationPrincipal AuthenticatedIdentity identity,
			@PathVariable UUID userId, @Valid @RequestBody UpdateUserStatusRequest request,
			@RequestHeader(value = CorrelationIdResolver.HEADER_NAME, required = false) String correlationHeader) {
		UUID correlationId = correlationIds.resolve(correlationHeader);
		UserAdminResponse response = UserAdminResponse.from(users.updateStatus(
				AuthenticatedActorFactory.from(identity), userId, request.active(), correlationId));
		return ResponseEntity.ok().header(CorrelationIdResolver.HEADER_NAME, correlationId.toString()).body(response);
	}

	@PutMapping("/{userId}/roles")
	public ResponseEntity<UserAdminResponse> replaceRoles(@AuthenticationPrincipal AuthenticatedIdentity identity,
			@PathVariable UUID userId, @Valid @RequestBody ReplaceUserRolesRequest request,
			@RequestHeader(value = CorrelationIdResolver.HEADER_NAME, required = false) String correlationHeader) {
		UUID correlationId = correlationIds.resolve(correlationHeader);
		UserAdminResponse response = UserAdminResponse.from(users.replaceRoles(
				AuthenticatedActorFactory.from(identity), userId, request.roles(), correlationId));
		return ResponseEntity.ok().header(CorrelationIdResolver.HEADER_NAME, correlationId.toString()).body(response);
	}
}
