package com.spacefit.customer.application;

import com.spacefit.shared.CurrentActor;
import com.spacefit.shared.CurrentActorView;
import org.springframework.stereotype.Component;

/**
 * Componente de aplicação que centraliza a verificação de authority do ator
 * atualmente autenticado.
 *
 * <p>Repete, na camada de aplicação, a mesma verificação de authority feita
 * pelos {@code @PreAuthorize} dos controllers, protegendo também chamadas
 * internas que não passam pela camada HTTP (por exemplo, invocações vindas de
 * outros módulos ou de listeners de mensageria).</p>
 */
@Component
final class CustomerActorAuthorization {

	private final CurrentActor currentActor;

	/**
	 * Constrói a autorização com a fonte do ator atualmente autenticado.
	 *
	 * @param currentActor provedor do ator autenticado corrente
	 */
	CustomerActorAuthorization(CurrentActor currentActor) {
		this.currentActor = currentActor;
	}

	/**
	 * Garante que existe um ator autenticado e que ele possui a authority
	 * exigida.
	 *
	 * @param authority nome da authority exigida (ver {@link CustomerPermissions})
	 * @return a visão do ator autenticado
	 * @throws UnauthenticatedCustomerException se não houver ator autenticado
	 * @throws CustomerAccessDeniedException se o ator não possuir a authority
	 *     exigida
	 */
	CurrentActorView require(String authority) {
		CurrentActorView actor = currentActor.find().orElseThrow(UnauthenticatedCustomerException::new);
		if (!actor.hasAuthority(authority)) {
			throw new CustomerAccessDeniedException();
		}
		return actor;
	}
}
