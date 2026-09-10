package com.spacefit.identity.application.model;

import com.spacefit.identity.domain.audit.AuditAction;
import com.spacefit.identity.domain.audit.AuditLog;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Projeção somente leitura de um registro de auditoria, utilizada para expor
 * eventos de auditoria através da camada de aplicação sem vazar detalhes
 * internos do modelo de domínio {@link AuditLog}.
 *
 * @param id           identificador único do registro de auditoria
 * @param userId       identificador do usuário/ator que realizou a ação
 *                     auditada; pode ser {@code null} para ações do sistema
 * @param action       tipo da ação registrada
 * @param resourceType tipo do recurso afetado pela ação (ex.: "USER")
 * @param resourceId   identificador do recurso afetado
 * @param timestamp    instante em que a ação ocorreu
 * @param correlationId identificador de correlação usado para rastrear o
 *                       fluxo de negócio associado ao evento
 * @param metadata     dados adicionais relevantes para o evento, em formato
 *                     chave/valor; sempre imutável
 */
public record AuditLogView(UUID id, UUID userId, AuditAction action, String resourceType,
		String resourceId, Instant timestamp, UUID correlationId, Map<String, String> metadata) {

	/**
	 * Construtor compacto que garante a imutabilidade do mapa de metadados,
	 * copiando-o defensivamente.
	 */
	public AuditLogView {
		metadata = Map.copyOf(metadata);
	}

	/**
	 * Cria uma projeção {@link AuditLogView} a partir de uma entidade de
	 * domínio {@link AuditLog}.
	 *
	 * @param auditLog entidade de domínio contendo os dados do registro de auditoria
	 * @return a projeção correspondente, pronta para ser exposta pela camada de aplicação
	 */
	public static AuditLogView from(AuditLog auditLog) {
		return new AuditLogView(auditLog.id(), auditLog.userId(), auditLog.action(), auditLog.resourceType(),
				auditLog.resourceId(), auditLog.timestamp(), auditLog.correlationId(), auditLog.metadata());
	}
}
