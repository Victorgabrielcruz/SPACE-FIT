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

/**
 * Controller REST administrativo responsável por listar as roles (papéis) disponíveis no sistema,
 * incluindo suas permissões associadas.
 *
 * <p>Todos os endpoints exigem a permissão {@code USER_MANAGE}, pois a listagem de roles é
 * utilizada principalmente para compor telas administrativas de atribuição de papéis a usuários.</p>
 */
@RestController
@RequestMapping("/api/v1/admin/roles")
@PreAuthorize("hasAuthority('USER_MANAGE')")
public class AdminRoleController {

	private final RoleQueryService roles;

	/**
	 * Cria o controller injetando o serviço de consulta de roles.
	 *
	 * @param roles serviço de aplicação responsável por consultar as roles cadastradas
	 */
	public AdminRoleController(RoleQueryService roles) {
		this.roles = roles;
	}

	/**
	 * Lista todas as roles cadastradas no sistema, junto com suas permissões.
	 *
	 * <p>Endpoint: {@code GET /api/v1/admin/roles}. Requer a permissão {@code USER_MANAGE}.</p>
	 *
	 * @param identity identidade autenticada extraída do contexto de segurança, usada para
	 *                 construir o {@code Actor} que executa a operação
	 * @return lista de {@link RoleResponse} representando todas as roles disponíveis; resposta
	 *         HTTP 200 (OK) em caso de sucesso e 403 (Forbidden) caso o usuário autenticado não
	 *         possua a permissão exigida
	 */
	@GetMapping
	public List<RoleResponse> list(@AuthenticationPrincipal AuthenticatedIdentity identity) {
		return roles.list(AuthenticatedActorFactory.from(identity)).stream().map(RoleResponse::from).toList();
	}
}
