package com.spacefit.identity.infrastructure.persistence;

import com.spacefit.identity.domain.audit.AuditAction;
import com.spacefit.identity.domain.audit.AuditLog;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "audit_log", schema = "identity")
class AuditLogEntity {

	@Id
	private UUID id;

	@Column(name = "user_id")
	private UUID userId;

	@Enumerated(EnumType.STRING)
	@Column(name = "action", nullable = false, length = 80)
	private AuditAction action;

	@Column(name = "resource_type", nullable = false, length = 80)
	private String resourceType;

	@Column(name = "resource_id", nullable = false, length = 160)
	private String resourceId;

	@Column(name = "timestamp", nullable = false, updatable = false)
	private Instant timestamp;

	@Column(name = "correlation_id", nullable = false, updatable = false)
	private UUID correlationId;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "metadata", nullable = false, columnDefinition = "jsonb")
	private Map<String, String> metadata = new LinkedHashMap<>();

	protected AuditLogEntity() {
	}

	AuditLogEntity(AuditLog auditLog) {
		this.id = auditLog.id();
		this.userId = auditLog.userId();
		this.action = auditLog.action();
		this.resourceType = auditLog.resourceType();
		this.resourceId = auditLog.resourceId();
		this.timestamp = auditLog.timestamp();
		this.correlationId = auditLog.correlationId();
		this.metadata = new LinkedHashMap<>(auditLog.metadata());
	}

	UUID id() { return id; }
	UUID userId() { return userId; }
	AuditAction action() { return action; }
	String resourceType() { return resourceType; }
	String resourceId() { return resourceId; }
	Instant timestamp() { return timestamp; }
	UUID correlationId() { return correlationId; }
	Map<String, String> metadata() { return metadata; }
}
