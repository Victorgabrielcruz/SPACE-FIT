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

@Service
public class AuditApplicationService {

	private final AuditLogRepository auditLogs;
	private final UuidGenerator uuidGenerator;
	private final Clock clock;

	public AuditApplicationService(AuditLogRepository auditLogs, UuidGenerator uuidGenerator, Clock clock) {
		this.auditLogs = auditLogs;
		this.uuidGenerator = uuidGenerator;
		this.clock = clock;
	}

	@Transactional
	public AuditLogView record(UUID actorId, AuditAction action, String resourceType, String resourceId,
			UUID correlationId, Map<String, String> metadata) {
		AuditLog auditLog = AuditLog.record(uuidGenerator.generate(), actorId, action, resourceType, resourceId,
				clock.instant(), correlationId, metadata);
		return AuditLogView.from(auditLogs.save(auditLog));
	}

	@Transactional(readOnly = true)
	@PreAuthorize("hasAuthority('AUDIT_READ')")
	public PageResult<AuditLogView> search(Actor actor, AuditSearchCriteria criteria, PageRequest pageRequest) {
		ActorAuthorization.require(actor, PermissionCode.AUDIT_READ);
		PageResult<AuditLog> result = auditLogs.search(criteria, pageRequest);
		return new PageResult<>(result.content().stream().map(AuditLogView::from).toList(),
				result.page(), result.size(), result.totalElements());
	}
}
