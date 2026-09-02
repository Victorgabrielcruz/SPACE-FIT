package com.spacefit.identity.api.admin;

import com.spacefit.identity.api.common.CorrelationIdResolver;
import com.spacefit.identity.api.common.IdentityExceptionHandler;
import com.spacefit.identity.application.UserManagementService;
import com.spacefit.identity.application.UserNotFoundException;
import com.spacefit.identity.application.model.AuthenticatedIdentity;
import com.spacefit.identity.application.model.PageResult;
import com.spacefit.identity.application.model.UserAdminView;
import com.spacefit.identity.domain.authorization.PermissionCode;
import com.spacefit.identity.domain.authorization.RoleCode;
import com.spacefit.identity.domain.user.LastOwnerException;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.core.MethodParameter;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AdminUserControllerTest {

	@Test
	void listsUsersWithPaginationAndWithoutInternalLoginData() throws Exception {
		UserManagementService users = mock(UserManagementService.class);
		UUID userId = UUID.randomUUID();
		Instant now = Instant.parse("2026-09-02T12:00:00Z");
		UserAdminView view = new UserAdminView(userId, "owner@spacefit.com", true, Set.of(RoleCode.OWNER),
				Set.of(PermissionCode.USER_MANAGE), now, now, now, 3);
		when(users.list(any(), any(), any())).thenReturn(new PageResult<>(java.util.List.of(view), 0, 20, 1));
		AuthenticatedIdentity identity = identity(userId);
		AdminUserController controller = new AdminUserController(users,
				new CorrelationIdResolver(UUID::randomUUID));
		MockMvc mvc = MockMvcBuilders.standaloneSetup(controller)
				.setCustomArgumentResolvers(identityResolver(identity))
				.setControllerAdvice(new IdentityExceptionHandler(Clock.fixed(now, ZoneOffset.UTC)))
				.build();

		mvc.perform(get("/api/v1/admin/users?page=0&size=20"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].id").value(userId.toString()))
				.andExpect(jsonPath("$.content[0].roles[0]").value("OWNER"))
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.totalPages").value(1))
				.andExpect(jsonPath("$.content[0].passwordHash").doesNotExist())
				.andExpect(jsonPath("$.content[0].failedLoginAttempts").doesNotExist())
				.andExpect(jsonPath("$.content[0].lockedUntil").doesNotExist())
				.andExpect(jsonPath("$.content[0].sessionId").doesNotExist());
	}

	@Test
	void returnsNotFoundContractWhenUserDoesNotExist() throws Exception {
		UserManagementService users = mock(UserManagementService.class);
		UUID userId = UUID.randomUUID();
		when(users.get(any(), eq(userId))).thenThrow(new UserNotFoundException(userId));

		mvc(users, identity(UUID.randomUUID())).perform(get("/api/v1/admin/users/{userId}", userId))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.error").value("USER_NOT_FOUND"))
				.andExpect(jsonPath("$.correlationId").isNotEmpty());
	}

	@Test
	void returnsConflictContractWhenTryingToDeactivateLastOwner() throws Exception {
		UserManagementService users = mock(UserManagementService.class);
		UUID userId = UUID.randomUUID();
		when(users.updateStatus(any(), eq(userId), anyBoolean(), any()))
				.thenThrow(new LastOwnerException());

		mvc(users, identity(UUID.randomUUID())).perform(patch("/api/v1/admin/users/{userId}/status", userId)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"active\":false}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.error").value("LAST_OWNER_REQUIRED"))
				.andExpect(jsonPath("$.correlationId").isNotEmpty());
	}

	private static MockMvc mvc(UserManagementService users, AuthenticatedIdentity identity) {
		Instant now = Instant.parse("2026-09-02T12:00:00Z");
		return MockMvcBuilders.standaloneSetup(new AdminUserController(users,
				new CorrelationIdResolver(UUID::randomUUID)))
				.setCustomArgumentResolvers(identityResolver(identity))
				.setControllerAdvice(new IdentityExceptionHandler(Clock.fixed(now, ZoneOffset.UTC)))
				.build();
	}

	private static AuthenticatedIdentity identity(UUID userId) {
		return new AuthenticatedIdentity() {
			@Override public UUID userId() { return userId; }
			@Override public Set<RoleCode> roles() { return Set.of(RoleCode.OWNER); }
			@Override public Set<PermissionCode> permissions() { return Set.of(PermissionCode.USER_MANAGE); }
		};
	}

	private static HandlerMethodArgumentResolver identityResolver(AuthenticatedIdentity identity) {
		return new HandlerMethodArgumentResolver() {
			@Override
			public boolean supportsParameter(MethodParameter parameter) {
				return parameter.hasParameterAnnotation(AuthenticationPrincipal.class);
			}

			@Override
			public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
					NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
				return identity;
			}
		};
	}
}
