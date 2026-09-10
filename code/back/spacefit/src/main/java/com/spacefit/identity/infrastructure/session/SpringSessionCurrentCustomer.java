package com.spacefit.identity.infrastructure.session;

import com.spacefit.shared.CurrentCustomer;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Optional;
import java.util.UUID;

/**
 * Adaptador de infraestrutura que implementa a porta técnica {@link CurrentCustomer} do módulo
 * {@code shared} usando o identificador de cliente armazenado na sessão HTTP.
 *
 * <p>Permite que outros módulos (como {@code order} ou {@code catalog}) obtenham o identificador
 * do cliente atualmente autenticado sem depender diretamente do Spring Security ou de detalhes de
 * sessão, apenas do contrato técnico {@link CurrentCustomer}. Retorna vazio quando não há
 * autenticação válida, quando a autenticação é anônima, ou quando a sessão não possui o
 * identificador de cliente associado (por exemplo, um usuário {@code OWNER} sem cadastro de
 * cliente).</p>
 */
@Component
final class SpringSessionCurrentCustomer implements CurrentCustomer {

	/**
	 * Resolve o identificador do cliente associado à sessão HTTP do usuário atualmente
	 * autenticado.
	 *
	 * @return um {@link Optional} contendo o identificador do cliente, ou
	 *         {@link Optional#empty()} caso não haja autenticação válida ou cliente associado
	 */
	@Override
	public Optional<UUID> findCustomerId() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || !authentication.isAuthenticated()
				|| authentication instanceof AnonymousAuthenticationToken) {
			return Optional.empty();
		}
		if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) {
			return Optional.empty();
		}
		HttpSession session = attributes.getRequest().getSession(false);
		Object customerId = session == null ? null
				: session.getAttribute(SpringSessionAdapter.CUSTOMER_ID_ATTRIBUTE);
		return customerId instanceof UUID id ? Optional.of(id) : Optional.empty();
	}
}
