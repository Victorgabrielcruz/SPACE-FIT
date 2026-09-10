package com.spacefit.catalog.infrastructure.integration;

import com.spacefit.catalog.application.port.CatalogSecurityContext;
import com.spacefit.shared.AuditApi;
import com.spacefit.shared.AuditCommand;
import com.spacefit.shared.CorrelationContext;
import com.spacefit.shared.CurrentActor;
import com.spacefit.shared.CurrentActorView;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

/**
 * Implementa o contexto técnico do catálogo, funcionando como ponte entre o módulo
 * {@code catalog} e os limites de identidade técnica da aplicação (ator autenticado,
 * auditoria e correlação), sem expor diretamente o Spring Security ao domínio.
 *
 * <p>Propaga o identificador do ator atual ({@code actorId}) e o identificador de
 * correlação ({@code correlationId}) da requisição corrente para as operações de
 * auditoria realizadas pelo módulo.</p>
 */
@Component
public class CatalogTechnicalContext implements CatalogSecurityContext {

	private final CurrentActor currentActor;
	private final AuditApi audit;
	private final CorrelationContext correlations;

	/**
	 * Cria o contexto técnico do catálogo.
	 *
	 * @param currentActor provedor do ator atualmente autenticado
	 * @param audit API de registro de auditoria
	 * @param correlations contexto de correlação da requisição corrente
	 */
	public CatalogTechnicalContext(CurrentActor currentActor, AuditApi audit, CorrelationContext correlations) {
		this.currentActor = currentActor;
		this.audit = audit;
		this.correlations = correlations;
	}

	/**
	 * Obtém o ator técnico atualmente autenticado, propagado a partir do contexto de
	 * segurança/identidade compartilhado.
	 *
	 * @return visão do ator autenticado atual
	 * @throws IllegalStateException se não houver ator autenticado no contexto atual
	 */
	public CurrentActorView requireActor() {
		return currentActor.find().orElseThrow(() -> new IllegalStateException("Authenticated actor is required"));
	}

	/**
	 * Obtém o identificador do ator técnico atualmente autenticado.
	 *
	 * @return identificador do usuário autenticado atual
	 * @throws IllegalStateException se não houver ator autenticado no contexto atual
	 */
	@Override
	public UUID requireActorId() {
		return requireActor().userId();
	}

	/**
	 * Registra uma entrada de auditoria para a ação realizada pelo ator atual,
	 * propagando o identificador de correlação da requisição corrente.
	 *
	 * @param action nome da ação auditada
	 * @param resourceType tipo do recurso afetado pela ação
	 * @param resourceId identificador do recurso afetado pela ação
	 * @param metadata metadados adicionais associados à ação auditada
	 * @throws IllegalStateException se não houver ator autenticado no contexto atual
	 */
	@Override
	public void audit(String action, String resourceType, UUID resourceId, Map<String, String> metadata) {
		audit.record(new AuditCommand(requireActor().userId(), action, resourceType,
				resourceId.toString(), correlations.correlationId(), metadata));
	}
}
