package com.spacefit.identity.infrastructure.security;

import com.spacefit.shared.CurrentActor;
import com.spacefit.shared.CurrentActorView;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Adaptador de infraestrutura que implementa a porta técnica {@link CurrentActor} do módulo
 * {@code shared} usando o {@link SecurityContextHolder} do Spring Security.
 *
 * <p>Permite que casos de uso de aplicação de qualquer módulo obtenham o ator atualmente
 * autenticado (identificador de usuário e autoridades concedidas) sem depender diretamente do
 * Spring Security, apenas do contrato técnico {@link CurrentActor}. Retorna vazio quando não há
 * autenticação válida ou quando o principal não é um {@link IdentityPrincipal} (por exemplo, em
 * contextos de execução sem usuário autenticado, como jobs em background).</p>
 */
@Component
final class SpringSecurityCurrentActor implements CurrentActor {

	/**
	 * Resolve o ator atualmente autenticado a partir do contexto de segurança da thread atual.
	 *
	 * @return um {@link Optional} contendo a {@link CurrentActorView} do usuário autenticado, ou
	 *         {@link Optional#empty()} caso não haja autenticação válida
	 */
	@Override
	public Optional<CurrentActorView> find() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || !authentication.isAuthenticated()
				|| !(authentication.getPrincipal() instanceof IdentityPrincipal principal)) {
			return Optional.empty();
		}
		return Optional.of(new CurrentActorView(principal.userId(), authentication.getAuthorities().stream()
				.map(GrantedAuthority::getAuthority).collect(Collectors.toUnmodifiableSet())));
	}
}
