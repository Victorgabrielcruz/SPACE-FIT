package com.spacefit.identity.api.admin;

import com.spacefit.identity.application.model.AuditLogView;
import com.spacefit.identity.domain.audit.AuditAction;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record AuditLogResponse(UUID id, UUID userId, AuditAction action, String resourceType,
		String resourceId, Instant timestamp, UUID correlationId, Map<String, String> metadata) {

	public AuditLogResponse {
		metadata = Map.copyOf(metadata);
	}

	public static AuditLogResponse from(AuditLogView view) {
		return new AuditLogResponse(view.id(), view.userId(), view.action(), view.resourceType(), view.resourceId(),
				view.timestamp(), view.correlationId(), view.metadata());
	}
}
