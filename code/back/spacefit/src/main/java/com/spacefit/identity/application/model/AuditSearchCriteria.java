package com.spacefit.identity.application.model;

import com.spacefit.identity.domain.DomainValidationException;
import com.spacefit.identity.domain.audit.AuditAction;

import java.time.Instant;
import java.util.UUID;

/**
 * Critérios de filtragem utilizados para pesquisar registros de auditoria.
 * Todos os campos são opcionais (podem ser {@code null}), atuando como
 * filtros que se combinam de forma restritiva (AND) na consulta.
 *
 * @param userId       filtra pelo usuário/ator que realizou a ação; {@code null} ignora este filtro
 * @param action       filtra pelo tipo de ação; {@code null} ignora este filtro
 * @param resourceType filtra pelo tipo de recurso afetado; strings em branco
 *                      são normalizadas para {@code null}
 * @param resourceId   filtra pelo identificador do recurso afetado; strings
 *                      em branco são normalizadas para {@code null}
 * @param from         início (inclusive) do período de busca; {@code null} ignora o limite inicial
 * @param to           fim (inclusive) do período de busca; {@code null} ignora o limite final
 */
public record AuditSearchCriteria(UUID userId, AuditAction action, String resourceType,
		String resourceId, Instant from, Instant to) {

	/**
	 * Construtor compacto que normaliza os campos de texto e valida que o
	 * período informado seja consistente (início não posterior ao fim).
	 *
	 * @throws DomainValidationException se {@code from} for posterior a {@code to}
	 */
	public AuditSearchCriteria {
		resourceType = normalize(resourceType);
		resourceId = normalize(resourceId);
		if (from != null && to != null && from.isAfter(to)) {
			throw new DomainValidationException("Audit period start cannot be after its end");
		}
	}

	/**
	 * Normaliza um valor textual, convertendo strings nulas ou em branco para {@code null}
	 * e removendo espaços em branco nas extremidades das demais.
	 *
	 * @param value valor textual a ser normalizado
	 * @return o valor normalizado, ou {@code null} se estiver vazio/em branco
	 */
	private static String normalize(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}
}
