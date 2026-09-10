package com.spacefit.identity.domain.authorization;

/**
 * Classifica a natureza de um {@link Actor} que executa uma ação no sistema.
 */
public enum ActorType {
	/** Ator representa um usuário humano autenticado no sistema. */
	USER,
	/** Ator representa o próprio sistema executando uma ação automatizada (por exemplo, um job). */
	SYSTEM
}
