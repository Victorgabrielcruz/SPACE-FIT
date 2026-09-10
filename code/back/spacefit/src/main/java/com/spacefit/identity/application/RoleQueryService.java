package com.spacefit.identity.application;

import com.spacefit.identity.application.model.RoleView;
import com.spacefit.identity.application.port.RoleRepository;
import com.spacefit.identity.domain.authorization.Actor;
import com.spacefit.identity.domain.authorization.PermissionCode;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Serviço de aplicação responsável por consultas relacionadas aos papéis
 * (roles) cadastrados no sistema, usado principalmente por interfaces
 * administrativas de gestão de usuários.
 */
@Service
public class RoleQueryService {

	private final RoleRepository roles;

	/**
	 * Cria o serviço de consulta de papéis.
	 *
	 * @param roles porta de persistência de papéis
	 */
	public RoleQueryService(RoleRepository roles) {
		this.roles = roles;
	}

	/**
	 * Lista todos os papéis cadastrados no sistema, com suas respectivas
	 * permissões associadas. Exige que o ator possua a permissão
	 * {@code USER_MANAGE}.
	 *
	 * @param actor ator autenticado que está solicitando a listagem
	 * @return lista de projeções ({@link RoleView}) de todos os papéis cadastrados
	 * @throws ApplicationAccessDeniedException se o ator não possuir a
	 *                                           permissão {@code USER_MANAGE}
	 *                                           (HTTP 403 Forbidden)
	 */
	@Transactional(readOnly = true)
	@PreAuthorize("hasAuthority('USER_MANAGE')")
	public List<RoleView> list(Actor actor) {
		ActorAuthorization.require(actor, PermissionCode.USER_MANAGE);
		return roles.findAll().stream().map(RoleView::from).toList();
	}
}
