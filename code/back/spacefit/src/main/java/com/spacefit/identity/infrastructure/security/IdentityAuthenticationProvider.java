package com.spacefit.identity.infrastructure.security;

import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.CharBuffer;

/**
 * {@link AuthenticationProvider} do Spring Security responsável por validar credenciais de
 * e-mail e senha contra os dados de usuário do módulo Identity.
 *
 * <p>Implementa a política de login anti-enumeração de contas: independentemente de o e-mail
 * existir ou não, o tempo de resposta e as mensagens de erro permanecem consistentes, evitando
 * que um atacante deduza a existência de uma conta a partir do comportamento da autenticação. Isso
 * é obtido comparando a senha informada com um hash fixo (dummy) quando o usuário não é
 * encontrado ({@link #userNotFoundPassword}), realizando o mesmo custo computacional de uma
 * comparação BCrypt real. Após validar as credenciais, também verifica se a conta está habilitada
 * ({@code active}) e não bloqueada temporariamente (política de bloqueio por tentativas falhas),
 * sempre reportando a mesma mensagem genérica de erro para não vazar detalhes do motivo da
 * falha.</p>
 */
@Component
final class IdentityAuthenticationProvider implements AuthenticationProvider {

	private static final String INVALID_CREDENTIALS = "Invalid credentials";

	private final UserDetailsService userDetailsService;
	private final PasswordEncoder passwordEncoder;
	private final String userNotFoundPassword;

	/**
	 * Cria o provedor de autenticação de identidade.
	 *
	 * @param userDetailsService serviço responsável por carregar os detalhes do usuário a partir
	 *        do e-mail
	 * @param passwordEncoder codificador de senhas (BCrypt) usado para validar e para gerar o
	 *        hash dummy usado na política anti-enumeração
	 */
	IdentityAuthenticationProvider(UserDetailsService userDetailsService, PasswordEncoder passwordEncoder) {
		this.userDetailsService = userDetailsService;
		this.passwordEncoder = passwordEncoder;
		this.userNotFoundPassword = passwordEncoder.encode("spacefit-user-not-found-timing-value");
	}

	/**
	 * Valida as credenciais informadas em uma {@link Authentication} não autenticada, retornando
	 * uma nova {@link Authentication} autenticada em caso de sucesso.
	 *
	 * <p>Executa, nesta ordem: (1) carregamento do usuário pelo e-mail (com verificação de senha
	 * dummy caso não encontrado, por timing consistency), (2) verificação de senha, (3)
	 * verificação de conta habilitada, (4) verificação de conta não bloqueada. Todas as falhas
	 * resultam na mesma mensagem genérica {@link #INVALID_CREDENTIALS}, sem detalhar a causa.</p>
	 *
	 * @param authentication token de autenticação contendo o e-mail (username) e a senha em
	 *        texto puro (credentials) como {@code char[]}
	 * @return uma nova {@link Authentication} autenticada, associada a um {@link IdentityPrincipal}
	 *         sem credenciais
	 * @throws AuthenticationException se as credenciais forem inválidas, a conta estiver
	 *         desabilitada ou bloqueada
	 */
	@Override
	public Authentication authenticate(Authentication authentication) throws AuthenticationException {
		char[] password = credentials(authentication);
		UserDetails principal;
		try {
			principal = userDetailsService.loadUserByUsername(authentication.getName());
		} catch (UsernameNotFoundException exception) {
			passwordEncoder.matches(CharBuffer.wrap(password), userNotFoundPassword);
			throw new BadCredentialsException(INVALID_CREDENTIALS);
		}
		boolean passwordMatches = passwordEncoder.matches(CharBuffer.wrap(password), principal.getPassword());
		if (!principal.isEnabled()) {
			throw new DisabledException(INVALID_CREDENTIALS);
		}
		if (!principal.isAccountNonLocked()) {
			throw new LockedException(INVALID_CREDENTIALS);
		}
		if (!passwordMatches) {
			throw new BadCredentialsException(INVALID_CREDENTIALS);
		}
		IdentityPrincipal authenticatedPrincipal = principal instanceof IdentityPrincipal identityPrincipal
				? identityPrincipal.withoutCredentials()
				: null;
		if (authenticatedPrincipal == null) {
			throw new BadCredentialsException(INVALID_CREDENTIALS);
		}
		return new UsernamePasswordAuthenticationToken(
				authenticatedPrincipal, null, authenticatedPrincipal.getAuthorities());
	}

	/**
	 * Extrai as credenciais (senha em texto puro) de uma {@link Authentication}, garantindo que
	 * estejam no formato esperado ({@code char[]}).
	 *
	 * @param authentication token de autenticação do qual as credenciais serão extraídas
	 * @return a senha em texto puro como array de caracteres
	 * @throws BadCredentialsException se as credenciais não estiverem no formato esperado
	 */
	private static char[] credentials(Authentication authentication) {
		Object credentials = authentication.getCredentials();
		if (credentials instanceof char[] password) {
			return password;
		}
		throw new BadCredentialsException(INVALID_CREDENTIALS);
	}

	/**
	 * Indica se este provider é capaz de processar o tipo de autenticação informado.
	 *
	 * @param authentication classe do token de autenticação a ser avaliado
	 * @return {@code true} se {@code authentication} for atribuível a
	 *         {@link UsernamePasswordAuthenticationToken}
	 */
	@Override
	public boolean supports(Class<?> authentication) {
		return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication);
	}
}
