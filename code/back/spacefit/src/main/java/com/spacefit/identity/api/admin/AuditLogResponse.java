package com.spacefit.identity.api.admin;

import com.spacefit.identity.application.model.AuditLogView;
import com.spacefit.identity.domain.audit.AuditAction;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * DTO de resposta que representa um registro de auditoria exposto pela API administrativa.
 *
 * @param id identificador único do registro de auditoria
 * @param userId identificador do usuário que executou (ou sofreu) a ação auditada
 * @param action tipo de ação registrada (ex.: criação, atualização, exclusão)
 * @param resourceType tipo do recurso afetado pela ação (ex.: "USER", "ROLE")
 * @param resourceId identificador do recurso afetado pela ação
 * @param timestamp instante em que a ação ocorreu
 * @param correlationId identificador de correlação usado para rastrear a requisição de origem
 * @param metadata metadados adicionais livres associados ao evento de auditoria, em formato
 *                 chave-valor (imutável)
 */
public record AuditLogResponse(UUID id, UUID userId, AuditAction action, String resourceType,
		String resourceId, Instant timestamp, UUID correlationId, Map<String, String> metadata) {

	/**
	 * Construtor compacto que garante a imutabilidade do mapa de metadados.
	 */
	public AuditLogResponse {
		metadata = Map.copyOf(metadata);
	}

	/**
	 * Converte uma visão de aplicação {@link AuditLogView} para o DTO de resposta da API.
	 *
	 * @param view visão de aplicação contendo os dados do registro de auditoria
	 * @return novo {@link AuditLogResponse} com os dados copiados de {@code view}
	 */
	public static AuditLogResponse from(AuditLogView view) {
		return new AuditLogResponse(view.id(), view.userId(), view.action(), view.resourceType(), view.resourceId(),
				view.timestamp(), view.correlationId(), view.metadata());
	}
}
