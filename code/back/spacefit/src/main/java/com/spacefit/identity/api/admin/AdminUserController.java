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

/**
 * Controller REST administrativo responsável pela gestão de usuários do sistema: listagem,
 * consulta individual, ativação/desativação de contas e atribuição de roles (papéis).
 *
 * <p>Todos os endpoints exigem a permissão {@code USER_MANAGE}. Operações de escrita (status e
 * roles) propagam um identificador de correlação ({@code X-Correlation-ID}) para fins de
 * rastreabilidade e auditoria entre serviços.</p>
 */
@Validated
@RestController
@RequestMapping("/api/v1/admin/users")
@PreAuthorize("hasAuthority('USER_MANAGE')")
public class AdminUserController {

	private final UserManagementService users;
	private final CorrelationIdResolver correlationIds;

	/**
	 * Cria o controller injetando o serviço de gestão de usuários e o resolvedor de
	 * identificadores de correlação.
	 *
	 * @param users serviço de aplicação responsável pelas operações de gestão de usuários
	 * @param correlationIds componente responsável por resolver/gerar o identificador de
	 *                       correlação usado em requisições e respostas
	 */
	public AdminUserController(UserManagementService users, CorrelationIdResolver correlationIds) {
		this.users = users;
		this.correlationIds = correlationIds;
	}

	/**
	 * Lista usuários de forma paginada, aplicando filtros opcionais por e-mail, status de
	 * atividade e role.
	 *
	 * <p>Endpoint: {@code GET /api/v1/admin/users}. Requer a permissão {@code USER_MANAGE}.</p>
	 *
	 * @param identity identidade autenticada extraída do contexto de segurança, usada para
	 *                 construir o {@code Actor} que executa a operação
	 * @param email filtro opcional por e-mail (busca exata ou parcial, conforme implementação
	 *              do serviço de aplicação)
	 * @param active filtro opcional por status de atividade da conta (ativo/inativo)
	 * @param role filtro opcional por role atribuída ao usuário
	 * @param page número da página desejada, iniciando em 0 (padrão {@code 0})
	 * @param size quantidade de itens por página, entre 1 e 100 (padrão {@code 20})
	 * @return página de {@link UserAdminResponse} contendo os usuários encontrados; resposta HTTP
	 *         200 (OK) em caso de sucesso, 400 (Bad Request) para parâmetros inválidos e 403
	 *         (Forbidden) caso o usuário autenticado não possua a permissão exigida
	 */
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

	/**
	 * Consulta os detalhes de um usuário específico pelo seu identificador.
	 *
	 * <p>Endpoint: {@code GET /api/v1/admin/users/{userId}}. Requer a permissão
	 * {@code USER_MANAGE}.</p>
	 *
	 * @param identity identidade autenticada extraída do contexto de segurança, usada para
	 *                 construir o {@code Actor} que executa a operação
	 * @param userId identificador do usuário a ser consultado
	 * @return {@link UserAdminResponse} com os dados completos do usuário; resposta HTTP 200 (OK)
	 *         em caso de sucesso, 404 (Not Found) caso o usuário não exista e 403 (Forbidden) caso
	 *         o usuário autenticado não possua a permissão exigida
	 */
	@GetMapping("/{userId}")
	public UserAdminResponse get(@AuthenticationPrincipal AuthenticatedIdentity identity,
			@PathVariable UUID userId) {
		return UserAdminResponse.from(users.get(AuthenticatedActorFactory.from(identity), userId));
	}

	/**
	 * Atualiza o status de atividade (ativo/inativo) de um usuário.
	 *
	 * <p>Endpoint: {@code PATCH /api/v1/admin/users/{userId}/status}. Requer a permissão
	 * {@code USER_MANAGE}.</p>
	 *
	 * @param identity identidade autenticada extraída do contexto de segurança, usada para
	 *                 construir o {@code Actor} que executa a operação
	 * @param userId identificador do usuário a ser atualizado
	 * @param request corpo da requisição contendo o novo status desejado (ativo/inativo)
	 * @param correlationHeader identificador de correlação opcional enviado pelo cliente no
	 *                          cabeçalho {@code X-Correlation-ID}; caso ausente, um novo
	 *                          identificador é gerado
	 * @return {@link ResponseEntity} contendo o {@link UserAdminResponse} atualizado e o cabeçalho
	 *         de correlação; resposta HTTP 200 (OK) em caso de sucesso, 404 (Not Found) caso o
	 *         usuário não exista, 409 (Conflict) em caso de conflito de concorrência otimista e 403
	 *         (Forbidden) caso o usuário autenticado não possua a permissão exigida
	 */
	@PatchMapping("/{userId}/status")
	public ResponseEntity<UserAdminResponse> updateStatus(@AuthenticationPrincipal AuthenticatedIdentity identity,
			@PathVariable UUID userId, @Valid @RequestBody UpdateUserStatusRequest request,
			@RequestHeader(value = CorrelationIdResolver.HEADER_NAME, required = false) String correlationHeader) {
		UUID correlationId = correlationIds.resolve(correlationHeader);
		UserAdminResponse response = UserAdminResponse.from(users.updateStatus(
				AuthenticatedActorFactory.from(identity), userId, request.active(), correlationId));
		return ResponseEntity.ok().header(CorrelationIdResolver.HEADER_NAME, correlationId.toString()).body(response);
	}

	/**
	 * Substitui integralmente o conjunto de roles atribuídas a um usuário pelo conjunto informado
	 * na requisição.
	 *
	 * <p>Endpoint: {@code PUT /api/v1/admin/users/{userId}/roles}. Requer a permissão
	 * {@code USER_MANAGE}.</p>
	 *
	 * @param identity identidade autenticada extraída do contexto de segurança, usada para
	 *                 construir o {@code Actor} que executa a operação
	 * @param userId identificador do usuário cujas roles serão substituídas
	 * @param request corpo da requisição contendo o novo conjunto de roles a ser atribuído
	 * @param correlationHeader identificador de correlação opcional enviado pelo cliente no
	 *                          cabeçalho {@code X-Correlation-ID}; caso ausente, um novo
	 *                          identificador é gerado
	 * @return {@link ResponseEntity} contendo o {@link UserAdminResponse} atualizado e o cabeçalho
	 *         de correlação; resposta HTTP 200 (OK) em caso de sucesso, 404 (Not Found) caso o
	 *         usuário ou alguma role não exista, 409 (Conflict) caso a atribuição viole regras de
	 *         negócio (por exemplo, remoção da última role de dono) e 403 (Forbidden) caso o
	 *         usuário autenticado não possua a permissão exigida
	 */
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
