package com.spacefit.identity.api.admin;

import com.spacefit.identity.api.common.AuthenticatedActorFactory;
import com.spacefit.identity.api.common.PageResponse;
import com.spacefit.identity.application.AuditApplicationService;
import com.spacefit.identity.application.model.AuditSearchCriteria;
import com.spacefit.identity.application.model.AuthenticatedIdentity;
import com.spacefit.identity.application.model.PageRequest;
import com.spacefit.identity.domain.audit.AuditAction;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.UUID;

/**
 * Controller REST administrativo responsável por expor a consulta ao histórico de auditoria
 * (audit trail) do módulo {@code identity}.
 *
 * <p>Todos os endpoints deste controller exigem a permissão {@code AUDIT_READ}, concedida via
 * {@link PreAuthorize} no nível da classe, refletindo o fato de que registros de auditoria contêm
 * informações sensíveis sobre ações de usuários e administradores dentro do e-commerce SPACE-FIT.</p>
 */
@Validated
@RestController
@RequestMapping("/api/v1/admin/audit-logs")
@PreAuthorize("hasAuthority('AUDIT_READ')")
public class AdminAuditController {

	private final AuditApplicationService audit;

	/**
	 * Cria o controller injetando o serviço de aplicação responsável pelas consultas de auditoria.
	 *
	 * @param audit serviço de aplicação que executa a busca paginada de registros de auditoria
	 */
	public AdminAuditController(AuditApplicationService audit) {
		this.audit = audit;
	}

	/**
	 * Busca registros de auditoria de forma paginada, aplicando filtros opcionais.
	 *
	 * <p>Endpoint: {@code GET /api/v1/admin/audit-logs}. Requer a permissão {@code AUDIT_READ}.</p>
	 *
	 * @param identity identidade autenticada extraída do contexto de segurança, usada para
	 *                 construir o {@code Actor} que executa a operação
	 * @param userId identificador do usuário alvo do registro de auditoria (filtro opcional)
	 * @param action tipo de ação auditada, por exemplo criação, atualização ou exclusão (filtro opcional)
	 * @param resourceType tipo do recurso afetado pela ação auditada (filtro opcional)
	 * @param resourceId identificador do recurso afetado pela ação auditada (filtro opcional)
	 * @param from instante inicial (inclusive) do intervalo de tempo pesquisado (filtro opcional)
	 * @param to instante final (inclusive) do intervalo de tempo pesquisado (filtro opcional)
	 * @param page número da página desejada, iniciando em 0 (padrão {@code 0})
	 * @param size quantidade de itens por página, entre 1 e 100 (padrão {@code 20})
	 * @return página de {@link AuditLogResponse} contendo os registros de auditoria encontrados;
	 *         resposta HTTP 200 (OK) em caso de sucesso, 400 (Bad Request) em caso de parâmetros
	 *         inválidos e 403 (Forbidden) caso o usuário autenticado não possua a permissão exigida
	 */
	@GetMapping
	public PageResponse<AuditLogResponse> search(@AuthenticationPrincipal AuthenticatedIdentity identity,
			@RequestParam(required = false) UUID userId,
			@RequestParam(required = false) AuditAction action,
			@RequestParam(required = false) String resourceType,
			@RequestParam(required = false) String resourceId,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return PageResponse.from(audit.search(AuthenticatedActorFactory.from(identity),
				new AuditSearchCriteria(userId, action, resourceType, resourceId, from, to),
				new PageRequest(page, size)), AuditLogResponse::from);
	}
}
