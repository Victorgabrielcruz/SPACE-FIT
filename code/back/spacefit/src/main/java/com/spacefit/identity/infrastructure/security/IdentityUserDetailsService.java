package com.spacefit.identity.infrastructure.security;

import com.spacefit.identity.application.port.UserRepository;
import com.spacefit.identity.domain.DomainValidationException;
import com.spacefit.identity.domain.user.NormalizedEmail;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.time.Clock;

/**
 * Implementação de {@link UserDetailsService} do Spring Security responsável por carregar os
 * dados de autenticação de um usuário a partir do módulo Identity.
 *
 * <p>Delega a busca à porta {@link UserRepository} e converte o agregado de domínio
 * {@link com.spacefit.identity.domain.user.User} encontrado em um {@link IdentityPrincipal}. Erros
 * de validação do e-mail informado (por exemplo, formato inválido) são tratados da mesma forma
 * que um usuário não encontrado, lançando sempre {@link UsernameNotFoundException} com a mesma
 * mensagem genérica, reforçando a política anti-enumeração de contas usada por
 * {@link IdentityAuthenticationProvider}.</p>
 */
@Service
final class IdentityUserDetailsService implements UserDetailsService {

	private static final String NOT_FOUND_MESSAGE = "Invalid credentials";

	private final UserRepository users;
	private final Clock clock;

	/**
	 * Cria o serviço de carregamento de detalhes de usuário.
	 *
	 * @param users porta de persistência de usuários usada para localizar o usuário pelo e-mail
	 * @param clock relógio usado para avaliar se o usuário está atualmente bloqueado
	 *        temporariamente
	 */
	IdentityUserDetailsService(UserRepository users, Clock clock) {
		this.users = users;
		this.clock = clock;
	}

	/**
	 * Carrega os detalhes de autenticação de um usuário a partir do seu e-mail (username).
	 *
	 * @param username e-mail do usuário a ser carregado
	 * @return o {@link IdentityPrincipal} correspondente ao usuário encontrado
	 * @throws UsernameNotFoundException se não existir usuário com o e-mail informado, ou se o
	 *         e-mail informado for inválido
	 */
	@Override
	public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
		try {
			return users.findByEmail(NormalizedEmail.of(username))
					.map(user -> IdentityPrincipal.from(user, clock))
					.orElseThrow(() -> new UsernameNotFoundException(NOT_FOUND_MESSAGE));
		} catch (DomainValidationException exception) {
			throw new UsernameNotFoundException(NOT_FOUND_MESSAGE);
		}
	}
}
