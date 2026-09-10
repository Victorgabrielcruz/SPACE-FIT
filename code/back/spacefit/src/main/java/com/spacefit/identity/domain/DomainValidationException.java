package com.spacefit.identity.domain;

/**
 * Exceção lançada quando um valor ou estado de domínio viola uma regra de validação
 * (invariante) do módulo Identity.
 *
 * <p>É utilizada de forma genérica pelos Value Objects e entidades do domínio (por exemplo,
 * {@code NormalizedEmail}, {@code PasswordHash}, {@code User}, {@code Role}, {@code Permission},
 * {@code AuditLog}) sempre que um construtor, factory method ou método de negócio recebe dados
 * inválidos, nulos, vazios, fora dos limites de tamanho permitidos ou que quebrem uma regra de
 * consistência do agregado.</p>
 */
public final class DomainValidationException extends IdentityDomainException {

	/**
	 * Cria a exceção com a mensagem descrevendo qual regra de validação foi violada.
	 *
	 * @param message descrição legível do motivo da falha de validação
	 */
	public DomainValidationException(String message) {
		super(message);
	}
}
