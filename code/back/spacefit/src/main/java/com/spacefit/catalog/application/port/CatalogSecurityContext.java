package com.spacefit.catalog.application.port;

import java.util.Map;
import java.util.UUID;

/**
 * Security and audit boundary supplied by the technical infrastructure.
 *
 * <p>Port de saída (outbound) que abstrai o acesso ao usuário autenticado corrente e o
 * registro de trilha de auditoria, implementado por um adapter que integra com a infraestrutura
 * de segurança (ex.: Spring Security).</p>
 */
public interface CatalogSecurityContext {

	/**
	 * Obtém o identificador do ator (usuário) autenticado atualmente na requisição corrente.
	 *
	 * @return identificador do usuário autenticado
	 * @throws IllegalStateException se não houver um usuário autenticado no contexto corrente
	 */
	UUID requireActorId();

	/**
	 * Registra uma entrada de auditoria para uma ação realizada sobre um recurso do catálogo.
	 *
	 * @param action nome da ação realizada (ex.: "CREATE_PRODUCT")
	 * @param resourceType tipo do recurso afetado (ex.: "product", "category")
	 * @param resourceId identificador do recurso afetado
	 * @param metadata dados adicionais de contexto relevantes para a auditoria
	 */
	void audit(String action, String resourceType, UUID resourceId, Map<String, String> metadata);
}
