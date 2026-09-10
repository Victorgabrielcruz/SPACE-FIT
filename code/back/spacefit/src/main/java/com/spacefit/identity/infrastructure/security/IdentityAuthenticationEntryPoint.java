package com.spacefit.identity.infrastructure.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * {@link AuthenticationEntryPoint} do Spring Security responsável por tratar requisições não
 * autenticadas que tentam acessar recursos protegidos.
 *
 * <p>É acionado quando uma {@link AuthenticationException} ocorre por ausência (ou invalidade)
 * de autenticação, respondendo com HTTP 401 (Unauthorized) em formato padronizado, através de
 * {@link IdentitySecurityErrorWriter}. Complementa {@link IdentityAccessDeniedHandler}, que trata
 * o cenário de usuário autenticado mas sem autorização suficiente (HTTP 403).</p>
 */
@Component
final class IdentityAuthenticationEntryPoint implements AuthenticationEntryPoint {

	private final IdentitySecurityErrorWriter errors;

	/**
	 * Cria o entry point de autenticação.
	 *
	 * @param errors componente responsável por escrever respostas de erro de segurança
	 *        padronizadas
	 */
	IdentityAuthenticationEntryPoint(IdentitySecurityErrorWriter errors) {
		this.errors = errors;
	}

	/**
	 * Trata uma tentativa de acesso não autenticado, respondendo com HTTP 401 (Unauthorized) em
	 * formato padronizado.
	 *
	 * @param request requisição HTTP que originou a falha de autenticação
	 * @param response resposta HTTP a ser escrita
	 * @param exception exceção que descreve a falha de autenticação
	 * @throws IOException se ocorrer um erro de E/S ao escrever a resposta
	 * @throws ServletException se ocorrer um erro de servlet ao escrever a resposta
	 */
	@Override
	public void commence(HttpServletRequest request, HttpServletResponse response,
			AuthenticationException exception) throws IOException, ServletException {
		errors.write(request, response, HttpServletResponse.SC_UNAUTHORIZED,
				"UNAUTHENTICATED", "Authentication is required");
	}
}
