package com.spacefit.identity.application.model;

import com.spacefit.identity.domain.authorization.RoleCode;

/**
 * Critérios de filtragem utilizados para pesquisar usuários na listagem
 * administrativa. Todos os campos são opcionais e se combinam de forma
 * restritiva (AND) na consulta.
 *
 * @param email  filtra por e-mail (comparação normalizada, case-insensitive);
 *               strings em branco são normalizadas para {@code null}
 * @param active filtra pelo status de ativação da conta; {@code null} ignora este filtro
 * @param role   filtra por usuários que possuam o papel informado; {@code null} ignora este filtro
 */
public record UserSearchCriteria(String email, Boolean active, RoleCode role) {

	/**
	 * Construtor compacto que normaliza o e-mail informado, convertendo-o para
	 * minúsculas e removendo espaços em branco nas extremidades.
	 */
	public UserSearchCriteria {
		email = email == null || email.isBlank() ? null : email.trim().toLowerCase();
	}
}
