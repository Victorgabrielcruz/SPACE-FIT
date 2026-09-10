package com.spacefit.identity;

import java.util.Optional;
import java.util.UUID;

/**
 * Minimal read boundary exposed pelo módulo Identity para os demais módulos do sistema.
 *
 * <p>Esta interface faz parte da API pública (Open Host Service) do módulo Identity no
 * contexto do Spring Modulith. Outros módulos (por exemplo, {@code order} ou {@code catalog})
 * devem consultar o status de um usuário exclusivamente através deste contrato, nunca acessando
 * diretamente as classes internas do pacote {@code domain}. Isso preserva o encapsulamento do
 * módulo e evita acoplamento indevido entre bounded contexts.</p>
 */
public interface IdentityQueryApi {

	/**
	 * Busca o status atual (ativo/inativo, roles e permissões) de um usuário pelo seu identificador.
	 *
	 * @param userId identificador único (UUID) do usuário a ser consultado; não pode ser {@code null}
	 * @return um {@link Optional} contendo o {@link IdentityUserStatus} correspondente, ou
	 *         {@link Optional#empty()} caso não exista usuário com o identificador informado
	 */
	Optional<IdentityUserStatus> findUserStatus(UUID userId);
}
