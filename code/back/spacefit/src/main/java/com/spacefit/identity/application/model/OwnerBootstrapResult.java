package com.spacefit.identity.application.model;

import java.util.UUID;

/**
 * Resultado do processo de bootstrap do primeiro usuário "owner" do sistema,
 * indicando qual foi o desfecho da operação.
 *
 * @param status      o status resultante do processo de bootstrap
 * @param ownerUserId identificador do usuário owner criado, quando o status
 *                    for {@link Status#CREATED}; {@code null} caso contrário
 */
public record OwnerBootstrapResult(Status status, UUID ownerUserId) {

	/**
	 * Possíveis desfechos do processo de bootstrap do primeiro owner.
	 */
	public enum Status {
		/** O recurso de bootstrap estava desabilitado; nenhuma ação foi realizada. */
		DISABLED,
		/** Já existia um owner ativo no sistema; nenhum novo usuário foi criado. */
		ALREADY_EXISTS,
		/** O usuário owner foi criado com sucesso. */
		CREATED
	}
}
