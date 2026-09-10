package com.spacefit.identity.infrastructure.security;

import com.spacefit.identity.application.port.AuthenticationPort;
import com.spacefit.identity.domain.user.NormalizedEmail;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Adaptador de infraestrutura que implementa a porta de saída {@link AuthenticationPort} usando
 * o mecanismo de autenticação do Spring Security.
 *
 * <p>Encapsula um {@link ProviderManager} configurado com um único
 * {@link IdentityAuthenticationProvider}, que valida credenciais (e-mail e senha) contra os dados
 * persistidos de {@link com.spacefit.identity.domain.user.User}. Em caso de sucesso, publica a
 * {@link Authentication} resultante no {@link SecurityContextHolder}, estabelecendo a sessão de
 * segurança usada pelo restante da cadeia de filtros do Spring Security (sessão server-side via
 * Spring Session JDBC). Em caso de falha, garante que nenhum contexto de segurança residual
 * permaneça associado à requisição.</p>
 */
@Component
final class AuthenticationManagerAdapter implements AuthenticationPort {

	private final AuthenticationManager authenticationManager;

	/**
	 * Cria o adaptador de autenticação, montando um {@link ProviderManager} com o provider de
	 * identidade informado.
	 *
	 * @param provider provedor de autenticação responsável por validar as credenciais do usuário
	 */
	AuthenticationManagerAdapter(IdentityAuthenticationProvider provider) {
		this.authenticationManager = new ProviderManager(provider);
	}

	/**
	 * Tenta autenticar um usuário com o e-mail e a senha em texto puro informados.
	 *
	 * <p>Em caso de sucesso, estabelece um novo {@link SecurityContext} com a autenticação
	 * resultante. Em caso de falha (credenciais inválidas, usuário inativo ou bloqueado), limpa
	 * qualquer contexto de segurança existente e retorna {@code false}, sem revelar ao chamador o
	 * motivo específico da falha (política anti-enumeração de contas).</p>
	 *
	 * @param email e-mail normalizado do usuário a ser autenticado
	 * @param rawPassword senha em texto puro informada para autenticação
	 * @return {@code true} se a autenticação foi bem-sucedida; {@code false} caso contrário
	 */
	@Override
	public boolean authenticate(NormalizedEmail email, char[] rawPassword) {
		try {
			Authentication request = UsernamePasswordAuthenticationToken.unauthenticated(email.value(), rawPassword);
			Authentication authenticated = authenticationManager.authenticate(request);
			SecurityContext context = SecurityContextHolder.createEmptyContext();
			context.setAuthentication(authenticated);
			SecurityContextHolder.setContext(context);
			return true;
		} catch (AuthenticationException exception) {
			SecurityContextHolder.clearContext();
			return false;
		}
	}
}
