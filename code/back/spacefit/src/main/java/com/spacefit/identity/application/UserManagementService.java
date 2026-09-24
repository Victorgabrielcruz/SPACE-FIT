package com.spacefit.identity.application;

import com.spacefit.identity.application.model.PageRequest;
import com.spacefit.identity.application.model.PageResult;
import com.spacefit.identity.application.model.UserAdminView;
import com.spacefit.identity.application.model.UserSearchCriteria;
import com.spacefit.identity.application.port.RoleRepository;
import com.spacefit.identity.application.port.SessionPort;
import com.spacefit.identity.application.port.UserRepository;
import com.spacefit.identity.domain.audit.AuditAction;
import com.spacefit.identity.domain.authorization.Actor;
import com.spacefit.identity.domain.authorization.PermissionCode;
import com.spacefit.identity.domain.authorization.Role;
import com.spacefit.identity.domain.authorization.RoleCode;
import com.spacefit.identity.domain.user.User;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Serviço de aplicação responsável pela gestão administrativa de usuários:
 * listagem/busca paginada, consulta individual, ativação/desativação de
 * contas e atribuição (substituição) de papéis (roles). Todas as operações
 * exigem que o ator possua a permissão {@code USER_MANAGE} e registram
 * eventos de auditoria quando efetivamente alteram o estado do usuário.
 */
@Service
public class UserManagementService {

	private final UserRepository users;
	private final RoleRepository roles;
	private final AuditApplicationService audit;
	private final SessionPort sessions;
	private final Clock clock;

	/**
	 * Cria o serviço de gestão de usuários com suas dependências.
	 *
	 * @param users    porta de persistência de usuários
	 * @param roles    porta de persistência de papéis (roles)
	 * @param audit    serviço de auditoria usado para registrar mudanças de status e papéis
	 * @param sessions porta de sessões, usada para invalidar sessões após desativação ou mudança de roles
	 * @param clock    relógio utilizado para carimbar os instantes das alterações
	 */
	public UserManagementService(UserRepository users, RoleRepository roles,
			AuditApplicationService audit, SessionPort sessions, Clock clock) {
		this.users = users;
		this.roles = roles;
		this.audit = audit;
		this.sessions = sessions;
		this.clock = clock;
	}

	/**
	 * Lista usuários de forma paginada, aplicando os critérios de busca
	 * informados (e-mail, status ativo, papel).
	 *
	 * @param actor       ator autenticado que está solicitando a listagem
	 * @param criteria    critérios de filtragem dos usuários
	 * @param pageRequest parâmetros de paginação (página e tamanho)
	 * @return página de resultados contendo as projeções administrativas dos usuários
	 * @throws ApplicationAccessDeniedException se o ator não possuir a
	 *                                           permissão {@code USER_MANAGE}
	 *                                           (HTTP 403 Forbidden)
	 */
	@Transactional(readOnly = true)
	@PreAuthorize("hasAuthority('USER_MANAGE')")
	public PageResult<UserAdminView> list(Actor actor, UserSearchCriteria criteria, PageRequest pageRequest) {
		requireUserManage(actor);
		PageResult<User> result = users.search(criteria, pageRequest);
		return new PageResult<>(result.content().stream().map(UserAdminView::from).toList(),
				result.page(), result.size(), result.totalElements());
	}

	/**
	 * Busca um usuário específico pelo seu identificador.
	 *
	 * @param actor  ator autenticado que está solicitando a consulta
	 * @param userId identificador do usuário a ser consultado
	 * @return a projeção administrativa do usuário encontrado
	 * @throws ApplicationAccessDeniedException se o ator não possuir a
	 *                                           permissão {@code USER_MANAGE}
	 *                                           (HTTP 403 Forbidden)
	 * @throws UserNotFoundException            se não existir usuário com o id
	 *                                           informado (HTTP 404 Not Found)
	 */
	@Transactional(readOnly = true)
	@PreAuthorize("hasAuthority('USER_MANAGE')")
	public UserAdminView get(Actor actor, UUID userId) {
		requireUserManage(actor);
		return UserAdminView.from(findUser(userId));
	}

	/**
	 * Ativa ou desativa a conta de um usuário. Ao desativar, garante que não
	 * seja o último owner ativo do sistema (regra de negócio impedindo perda de
	 * acesso administrativo). Quando o status efetivamente muda, registra um
	 * evento de auditoria e, em caso de desativação, invalida todas as sessões
	 * ativas do usuário.
	 *
	 * @param actor         ator autenticado que está executando a alteração
	 * @param userId        identificador do usuário alvo da alteração
	 * @param active        {@code true} para ativar, {@code false} para desativar
	 * @param correlationId identificador de correlação para rastreabilidade do evento de auditoria
	 * @return a projeção administrativa do usuário após a alteração
	 * @throws ApplicationAccessDeniedException se o ator não possuir a
	 *                                           permissão {@code USER_MANAGE}
	 *                                           (HTTP 403 Forbidden)
	 * @throws UserNotFoundException            se não existir usuário com o id
	 *                                           informado (HTTP 404 Not Found)
	 */
	@Transactional
	@PreAuthorize("hasAuthority('USER_MANAGE')")
	public UserAdminView updateStatus(Actor actor, UUID userId, boolean active, UUID correlationId) {
		requireUserManage(actor);
		User user = findUser(userId);
		boolean previousStatus = user.active();
		if (active) {
			user.activate(clock.instant());
		} else {
			user.deactivate(users.existsAnotherActiveOwner(userId), clock.instant());
		}
		users.save(user);
		if (previousStatus != active) {
			audit.record(actor.userId(), AuditAction.USER_STATUS_CHANGED, "USER", userId.toString(), correlationId,
					Map.of("previousStatus", Boolean.toString(previousStatus),
							"newStatus", Boolean.toString(active), "targetUserId", userId.toString()));
			if (!active) {
				sessions.invalidateAllForPrincipal(user.email().value());
			}
		}
		return UserAdminView.from(user);
	}

	/**
	 * Substitui integralmente o conjunto de papéis (roles) atribuídos a um
	 * usuário. Garante que ao menos um papel seja informado e que a remoção do
	 * papel OWNER não deixe o sistema sem nenhum owner ativo. Registra um
	 * evento de auditoria e invalida as sessões existentes caso o conjunto de papéis
	 * efetivamente mude. Uma falha na invalidação é propagada para abortar a alteração.
	 *
	 * @param actor          ator autenticado que está executando a alteração
	 * @param userId         identificador do usuário alvo da alteração
	 * @param requestedCodes conjunto de códigos de papéis desejado para o usuário
	 * @param correlationId  identificador de correlação para rastreabilidade do evento de auditoria
	 * @return a projeção administrativa do usuário após a alteração
	 * @throws ApplicationAccessDeniedException se o ator não possuir a
	 *                                           permissão {@code USER_MANAGE}
	 *                                           (HTTP 403 Forbidden)
	 * @throws InvalidRoleSelectionException    se {@code requestedCodes} for
	 *                                           {@code null} ou vazio (HTTP 400 Bad Request)
	 * @throws UserNotFoundException            se não existir usuário com o id
	 *                                           informado (HTTP 404 Not Found)
	 * @throws RoleNotFoundException            se algum dos códigos de papel
	 *                                           informados não existir no
	 *                                           repositório de papéis (HTTP 500,
	 *                                           erro de configuração/dados)
	 */
	@Transactional
	@PreAuthorize("hasAuthority('USER_MANAGE')")
	public UserAdminView replaceRoles(Actor actor, UUID userId, Set<RoleCode> requestedCodes, UUID correlationId) {
		requireUserManage(actor);
		if (requestedCodes == null || requestedCodes.isEmpty()) {
			throw new InvalidRoleSelectionException("At least one role is required");
		}
		User user = findUser(userId);
		Set<RoleCode> previousCodes = user.roles().stream().map(Role::code).collect(Collectors.toUnmodifiableSet());
		Set<Role> requestedRoles = roles.findAllByCode(Set.copyOf(requestedCodes));
		Set<RoleCode> foundCodes = requestedRoles.stream().map(Role::code).collect(Collectors.toUnmodifiableSet());
		requestedCodes.stream().filter(code -> !foundCodes.contains(code)).findFirst()
				.ifPresent(code -> { throw new RoleNotFoundException(code); });
		user.replaceRoles(requestedRoles, users.existsAnotherActiveOwner(userId), clock.instant());
		users.save(user);
		Set<RoleCode> newCodes = user.roles().stream().map(Role::code).collect(Collectors.toUnmodifiableSet());
		if (!previousCodes.equals(newCodes)) {
			audit.record(actor.userId(), AuditAction.USER_ROLE_CHANGED, "USER", userId.toString(), correlationId,
					Map.of("previousRoles", sortedCodes(previousCodes), "newRoles", sortedCodes(newCodes),
							"targetUserId", userId.toString()));
			sessions.invalidateAllForPrincipal(user.email().value());
		}
		return UserAdminView.from(user);
	}

	/**
	 * Localiza um usuário pelo seu identificador ou lança exceção caso não exista.
	 *
	 * @param userId identificador do usuário a ser localizado
	 * @return o usuário de domínio encontrado
	 * @throws UserNotFoundException se não existir usuário com o id informado
	 */
	private User findUser(UUID userId) {
		return users.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
	}

	/**
	 * Verifica se o ator possui a permissão {@code USER_MANAGE}, exigida por
	 * todas as operações deste serviço.
	 *
	 * @param actor ator autenticado a ser verificado
	 * @throws ApplicationAccessDeniedException se o ator não possuir a permissão necessária
	 */
	private void requireUserManage(Actor actor) {
		ActorAuthorization.require(actor, PermissionCode.USER_MANAGE);
	}

	/**
	 * Converte um conjunto de códigos de papéis em uma representação textual
	 * ordenada e separada por vírgulas, útil para registrar nos metadados dos
	 * eventos de auditoria.
	 *
	 * @param codes conjunto de códigos de papéis a serem formatados
	 * @return string com os códigos ordenados alfabeticamente e separados por vírgula
	 */
	private String sortedCodes(Set<RoleCode> codes) {
		return codes.stream().map(Enum::name).sorted().collect(Collectors.joining(","));
	}
}
