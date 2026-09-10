package com.spacefit.customer.application.model;

/**
 * Critérios de busca administrativa de clientes, usados por
 * {@link com.spacefit.customer.application.CustomerAdminService#list}.
 *
 * @param name filtro opcional por nome (busca parcial), normalizado (trim)
 *     e convertido para {@code null} quando vazio
 * @param active filtro opcional por status ativo/inativo; {@code null}
 *     indica ausência de filtro por status
 */
public record CustomerSearchCriteria(String name, Boolean active) {

	/** Normaliza (trim) o nome informado, convertendo entradas vazias em {@code null}. */
	public CustomerSearchCriteria {
		name = name == null || name.isBlank() ? null : name.trim();
	}
}
