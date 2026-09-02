package com.spacefit.identity.application.model;

import com.spacefit.identity.domain.audit.AuditAction;
import com.spacefit.identity.domain.audit.AuditLog;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record AuditLogView(UUID id, UUID userId, AuditAction action, String resourceType,
		String resourceId, Instant timestamp, UUID correlationId, Map<String, String> metadata) {

	public AuditLogView {
		metadata = Map.copyOf(metadata);
	}

	public static AuditLogView from(AuditLog auditLog) {
		return new AuditLogView(auditLog.id(), auditLog.userId(), auditLog.action(), auditLog.resourceType(),
				auditLog.resourceId(), auditLog.timestamp(), auditLog.correlationId(), auditLog.metadata());
	}
}
