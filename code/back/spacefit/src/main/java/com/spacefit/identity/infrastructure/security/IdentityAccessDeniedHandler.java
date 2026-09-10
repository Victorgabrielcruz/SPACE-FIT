package com.spacefit.identity.infrastructure.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Handler do Spring Security responsável por tratar tentativas de acesso a recursos por um
 * usuário autenticado que não possui a autorização (role/permission) necessária.
 *
 * <p>Implementa {@link AccessDeniedHandler}, sendo acionado quando uma
 * {@link AccessDeniedException} é lançada durante a avaliação de autorização (por exemplo, method
 * security ou regras de autorização HTTP). Diferencia-se de
 * {@link IdentityAuthenticationEntryPoint} por responder com HTTP 403 (Forbidden), indicando que
 * o usuário está autenticado mas não tem permissão, ao contrário do 401 (Unauthorized) usado
 * quando não há autenticação alguma. A resposta é escrita em formato padronizado através de
 * {@link IdentitySecurityErrorWriter}, mantendo consistência com os demais erros de segurança do
 * módulo.</p>
 */
@Component
final class IdentityAccessDeniedHandler implements AccessDeniedHandler {

	private final IdentitySecurityErrorWriter errors;

	/**
	 * Cria o handler de acesso negado.
	 *
	 * @param errors componente responsável por escrever respostas de erro de segurança
	 *        padronizadas
	 */
	IdentityAccessDeniedHandler(IdentitySecurityErrorWriter errors) {
		this.errors = errors;
	}

	/**
	 * Trata uma tentativa de acesso negado, respondendo com HTTP 403 (Forbidden) em formato
	 * padronizado, sem detalhar qual autorização específica faltou.
	 *
	 * @param request requisição HTTP que originou a negação de acesso
	 * @param response resposta HTTP a ser escrita
	 * @param exception exceção que descreve a negação de acesso
	 * @throws IOException se ocorrer um erro de E/S ao escrever a resposta
	 * @throws ServletException se ocorrer um erro de servlet ao escrever a resposta
	 */
	@Override
	public void handle(HttpServletRequest request, HttpServletResponse response,
			AccessDeniedException exception) throws IOException, ServletException {
		errors.write(request, response, HttpServletResponse.SC_FORBIDDEN,
				"ACCESS_DENIED", "You do not have permission to perform this operation");
	}
}
