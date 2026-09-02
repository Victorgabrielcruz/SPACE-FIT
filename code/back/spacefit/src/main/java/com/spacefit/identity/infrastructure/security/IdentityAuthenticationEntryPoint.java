package com.spacefit.identity.infrastructure.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
final class IdentityAuthenticationEntryPoint implements AuthenticationEntryPoint {

	private final IdentitySecurityErrorWriter errors;

	IdentityAuthenticationEntryPoint(IdentitySecurityErrorWriter errors) {
		this.errors = errors;
	}

	@Override
	public void commence(HttpServletRequest request, HttpServletResponse response,
			AuthenticationException exception) throws IOException, ServletException {
		errors.write(request, response, HttpServletResponse.SC_UNAUTHORIZED,
				"UNAUTHENTICATED", "Authentication is required");
	}
}
