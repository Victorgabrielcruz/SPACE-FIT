package com.spacefit.identity.application;

import com.spacefit.identity.application.model.AuditLogView;
import com.spacefit.identity.application.model.AuditSearchCriteria;
import com.spacefit.identity.application.model.PageRequest;
import com.spacefit.identity.application.model.PageResult;
import com.spacefit.identity.application.port.AuditLogRepository;
import com.spacefit.identity.application.port.UuidGenerator;
import com.spacefit.identity.domain.audit.AuditAction;
import com.spacefit.identity.domain.audit.AuditLog;
import com.spacefit.identity.domain.authorization.Actor;
import com.spacefit.identity.domain.authorization.PermissionCode;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Map;
import java.util.UUID;

/**
 * Serviço de aplicação responsável por registrar e consultar os logs de
 * auditoria do módulo {@code identity}. Toda ação sensível do sistema (login,
 * criação de usuários, mudança de papéis, etc.) deve ser registrada através
 * deste serviço, garantindo rastreabilidade das operações realizadas por cada
 * ator (usuário/sistema).
 */
@Service
public class AuditApplicationService {

	private final AuditLogRepository auditLogs;
	private final UuidGenerator uuidGenerator;
	private final Clock clock;

	/**
	 * Cria o serviço de auditoria com suas dependências de infraestrutura.
	 *
	 * @param auditLogs     porta de persistência dos registros de auditoria
	 * @param uuidGenerator gerador de identificadores únicos para os novos registros
	 * @param clock         relógio utilizado para carimbar o instante do evento,
	 *                      permitindo controle determinístico em testes
	 */
	public AuditApplicationService(AuditLogRepository auditLogs, UuidGenerator uuidGenerator, Clock clock) {
		this.auditLogs = auditLogs;
		this.uuidGenerator = uuidGenerator;
		this.clock = clock;
	}

	/**
	 * Registra um novo evento de auditoria de forma transacional. Este método é
	 * chamado internamente por diversos casos de uso (ex.: bootstrap do owner,
	 * alteração de status/roles de usuário) sempre que uma ação relevante ocorre.
	 *
	 * @param actorId      identificador do usuário/ator que executou a ação;
	 *                     pode ser {@code null} quando a ação é originada pelo
	 *                     próprio sistema (ex.: bootstrap inicial)
	 * @param action       tipo da ação realizada (enum de domínio)
	 * @param resourceType tipo do recurso afetado (ex.: "USER")
	 * @param resourceId   identificador do recurso afetado
	 * @param correlationId identificador de correlação usado para rastrear a
	 *                       requisição/fluxo de negócio de ponta a ponta
	 * @param metadata     dados adicionais relevantes para o evento, em formato
	 *                     chave/valor
	 * @return a projeção ({@link AuditLogView}) do registro de auditoria recém-criado
	 */
	@Transactional
	public AuditLogView record(UUID actorId, AuditAction action, String resourceType, String resourceId,
			UUID correlationId, Map<String, String> metadata) {
		AuditLog auditLog = AuditLog.record(uuidGenerator.generate(), actorId, action, resourceType, resourceId,
				clock.instant(), correlationId, metadata);
		return AuditLogView.from(auditLogs.save(auditLog));
	}

	/**
	 * Busca os registros de auditoria de forma paginada, aplicando os critérios
	 * de filtro informados. Exige que o ator possua a permissão
	 * {@code AUDIT_READ}.
	 *
	 * @param actor       ator autenticado que está solicitando a consulta
	 * @param criteria    critérios de filtragem (usuário, ação, período, etc.)
	 * @param pageRequest parâmetros de paginação (página e tamanho)
	 * @return página de resultados contendo as projeções dos registros de auditoria
	 * @throws ApplicationAccessDeniedException se o ator não possuir a permissão
	 *                                           {@code AUDIT_READ} (HTTP 403)
	 */
	@Transactional(readOnly = true)
	@PreAuthorize("hasAuthority('AUDIT_READ')")
	public PageResult<AuditLogView> search(Actor actor, AuditSearchCriteria criteria, PageRequest pageRequest) {
		ActorAuthorization.require(actor, PermissionCode.AUDIT_READ);
		PageResult<AuditLog> result = auditLogs.search(criteria, pageRequest);
		return new PageResult<>(result.content().stream().map(AuditLogView::from).toList(),
				result.page(), result.size(), result.totalElements());
	}
}
