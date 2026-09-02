package com.spacefit.identity.infrastructure.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
final class IdentityAccessDeniedHandler implements AccessDeniedHandler {

	private final IdentitySecurityErrorWriter errors;

	IdentityAccessDeniedHandler(IdentitySecurityErrorWriter errors) {
		this.errors = errors;
	}

	@Override
	public void handle(HttpServletRequest request, HttpServletResponse response,
			AccessDeniedException exception) throws IOException, ServletException {
		errors.write(request, response, HttpServletResponse.SC_FORBIDDEN,
				"ACCESS_DENIED", "You do not have permission to perform this operation");
	}
}
