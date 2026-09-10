package com.spacefit.identity.domain.authorization;

import com.spacefit.identity.domain.DomainValidationException;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Representa quem está executando uma ação no sistema para fins de autorização e auditoria.
 *
 * <p>Um {@code Actor} pode ser um usuário autenticado ({@link ActorType#USER}) ou o próprio
 * sistema executando uma ação automatizada ({@link ActorType#SYSTEM}, por exemplo, um job
 * agendado). Quando o tipo é {@code USER}, o {@code userId} é obrigatório; para {@code SYSTEM},
 * o {@code userId} pode ser {@code null}.</p>
 *
 * @param userId identificador do usuário ator, obrigatório quando {@code type} for
 *        {@link ActorType#USER}; pode ser {@code null} para atores do tipo {@link ActorType#SYSTEM}
 * @param type tipo do ator (usuário humano ou sistema); nunca {@code null}
 * @param permissions conjunto imutável de permissões efetivas concedidas a este ator
 */
public record Actor(UUID userId, ActorType type, Set<PermissionCode> permissions) {

	/**
	 * Construtor canônico compacto que valida o ator e transforma o conjunto de permissões em
	 * uma cópia imutável.
	 *
	 * @throws DomainValidationException se {@code type} for {@code null}, se um ator do tipo
	 *         {@link ActorType#USER} não tiver {@code userId}, ou se {@code permissions} for
	 *         {@code null} ou contiver elementos nulos
	 */
	public Actor {
		type = Objects.requireNonNull(type, "Actor type is required");
		if (type == ActorType.USER && userId == null) {
			throw new DomainValidationException("A user actor requires a user id");
		}
		if (permissions == null || permissions.stream().anyMatch(Objects::isNull)) {
			throw new DomainValidationException("Actor permissions are required and cannot contain null");
		}
		permissions = Collections.unmodifiableSet(new LinkedHashSet<>(permissions));
	}

	/**
	 * Verifica se este ator possui a permissão informada.
	 *
	 * @param permissionCode código da permissão a ser verificada
	 * @return {@code true} se o ator possuir a permissão informada, {@code false} caso contrário
	 */
	public boolean hasPermission(PermissionCode permissionCode) {
		return permissions.contains(permissionCode);
	}
}
