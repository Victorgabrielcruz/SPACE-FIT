package com.spacefit.identity.api.auth;

import org.springframework.security.web.csrf.CsrfToken;

public record CsrfResponse(String token, String headerName, String parameterName) {

	public static CsrfResponse from(CsrfToken token) {
		return new CsrfResponse(token.getToken(), token.getHeaderName(), token.getParameterName());
	}
}
