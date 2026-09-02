package com.spacefit.identity.infrastructure.security;

import com.spacefit.identity.api.common.CorrelationIdResolver;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
final class CorrelationIdFilter extends OncePerRequestFilter {

	private final HttpCorrelationContext correlations;

	CorrelationIdFilter(HttpCorrelationContext correlations) {
		this.correlations = correlations;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
			FilterChain filterChain) throws ServletException, IOException {
		UUID correlationId = correlations.correlationId(request);
		response.setHeader(CorrelationIdResolver.HEADER_NAME, correlationId.toString());
		filterChain.doFilter(request, response);
	}
}
