package com.spacefit.identity.domain.authorization;

/**
 * Enumera os papéis (roles) suportados pelo sistema SPACE-FIT.
 *
 * <p>Cada constante indica, através de {@link #isReservedForFutureUse()}, se a role já pode ser
 * ativada e utilizada nesta versão (MVP) do sistema ou se está reservada para uma versão futura,
 * caso em que {@link Role} impede sua ativação.</p>
 */
public enum RoleCode {
	/** Cliente final da loja; disponível desde o MVP. */
	CUSTOMER(false),
	/** Proprietário do negócio, com acesso administrativo completo; disponível desde o MVP. */
	OWNER(false),
	/** Funcionário/colaborador da loja; reservado para uso futuro (ainda não ativável no MVP). */
	EMPLOYEE(true),
	/** Gerente com permissões intermediárias; reservado para uso futuro (ainda não ativável no MVP). */
	MANAGER(true);

	private final boolean reservedForFutureUse;

	RoleCode(boolean reservedForFutureUse) {
		this.reservedForFutureUse = reservedForFutureUse;
	}

	/**
	 * Indica se esta role está reservada para uma versão futura do sistema e, portanto, não pode
	 * ser ativada na versão atual (MVP).
	 *
	 * @return {@code true} se a role ainda não estiver disponível para ativação; {@code false} caso já esteja
	 */
	public boolean isReservedForFutureUse() {
		return reservedForFutureUse;
	}
}
