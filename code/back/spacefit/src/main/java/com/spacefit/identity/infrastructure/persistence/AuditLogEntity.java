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

/**
 * Entidade JPA que mapeia o agregado de domínio {@link AuditLog} para a tabela
 * {@code identity.audit_log}.
 *
 * <p>Representa a persistência técnica (relacional, via Hibernate/JPA) de um registro de
 * auditoria append-only: uma vez criado, um {@code AuditLogEntity} nunca é atualizado ou
 * removido, refletindo a regra de negócio de que ações críticas do sistema devem manter um
 * histórico imutável. A conversão entre esta entidade e o agregado de domínio {@link AuditLog}
 * é responsabilidade exclusiva de {@link IdentityPersistenceMapper}, que mantém o domínio isolado
 * de detalhes de persistência (anotações JPA, tipos de coluna, etc.).</p>
 */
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

	/**
	 * Construtor padrão exigido pelo JPA/Hibernate para instanciação via reflexão.
	 */
	protected AuditLogEntity() {
	}

	/**
	 * Cria uma entidade de persistência a partir de um agregado de domínio {@link AuditLog}.
	 *
	 * @param auditLog agregado de domínio do qual os dados serão copiados
	 */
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

	/** @return o identificador único do registro de auditoria */
	UUID id() { return id; }
	/** @return o identificador do usuário associado ao evento, ou {@code null} para ações do sistema */
	UUID userId() { return userId; }
	/** @return a ação de auditoria registrada */
	AuditAction action() { return action; }
	/** @return o tipo do recurso afetado pela ação auditada */
	String resourceType() { return resourceType; }
	/** @return o identificador do recurso afetado pela ação auditada */
	String resourceId() { return resourceId; }
	/** @return o instante UTC em que a ação foi registrada */
	Instant timestamp() { return timestamp; }
	/** @return o identificador de correlação associado à requisição que originou o evento */
	UUID correlationId() { return correlationId; }
	/** @return os metadados adicionais associados ao evento de auditoria */
	Map<String, String> metadata() { return metadata; }
}
