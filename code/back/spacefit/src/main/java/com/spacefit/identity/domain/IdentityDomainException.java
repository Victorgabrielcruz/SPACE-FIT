package com.spacefit.identity.domain;

/**
 * Superclasse abstrata para todas as exceções de domínio (regras de negócio) do módulo Identity.
 *
 * <p>É uma {@link RuntimeException} não verificada (unchecked) que serve como raiz da hierarquia
 * de exceções específicas do domínio Identity, como {@link DomainValidationException},
 * {@code InvalidAuditMetadataException}, {@code InactiveRoleException},
 * {@code UserInactiveException}, {@code UserLockedException} e {@code LastOwnerException}.
 * Permite que camadas superiores (aplicação, API) capturem todas as falhas de regras de negócio
 * do domínio de forma unificada, se necessário.</p>
 */
public abstract class IdentityDomainException extends RuntimeException {

	/**
	 * Constrói a exceção de domínio com a mensagem explicando a regra de negócio violada.
	 *
	 * @param message descrição legível do motivo da falha
	 */
	protected IdentityDomainException(String message) {
		super(message);
	}
}
