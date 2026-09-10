package com.spacefit.identity.api.auth;

import org.springframework.security.web.csrf.CsrfToken;

/**
 * DTO de resposta que representa um token CSRF emitido pelo Spring Security, incluindo as
 * informações necessárias para o cliente enviá-lo corretamente em requisições subsequentes.
 *
 * @param token valor do token CSRF a ser enviado nas próximas requisições de escrita
 * @param headerName nome do cabeçalho HTTP no qual o token deve ser enviado
 * @param parameterName nome do parâmetro de formulário alternativo no qual o token pode ser enviado
 */
public record CsrfResponse(String token, String headerName, String parameterName) {

	/**
	 * Converte um {@link CsrfToken} do Spring Security para o DTO de resposta da API.
	 *
	 * @param token token CSRF resolvido pelo Spring Security para a requisição atual
	 * @return novo {@link CsrfResponse} com os dados extraídos de {@code token}
	 */
	public static CsrfResponse from(CsrfToken token) {
		return new CsrfResponse(token.getToken(), token.getHeaderName(), token.getParameterName());
	}
}
