package com.spacefit.identity.domain.user;

/**
 * Representa o status do processo assíncrono/orquestrado de registro de um cliente e sua
 * eventual associação a um cadastro de cliente (customer) em outro módulo do sistema.
 *
 * <p>Esse status é relevante apenas para usuários criados através do fluxo de auto-registro de
 * clientes; usuários gerenciados internamente (funcionários, owners) usam
 * {@link #NOT_APPLICABLE}.</p>
 */
public enum CustomerRegistrationStatus {
	/** O usuário não passou pelo fluxo de registro de cliente (por exemplo, usuário gerenciado internamente). */
	NOT_APPLICABLE,
	/** O registro do cliente foi iniciado e ainda aguarda confirmação/associação com o customer. */
	PENDING,
	/** O registro do cliente foi concluído com sucesso e o usuário está associado a um customer ativo. */
	ACTIVE,
	/** O registro do cliente falhou e o usuário permanece inativo. */
	FAILED
}
