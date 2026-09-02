package com.spacefit.identity.infrastructure.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

@ConfigurationProperties(prefix = "spacefit.security")
public final class IdentitySecurityProperties {

	private List<String> allowedOrigins = new ArrayList<>(List.of("http://localhost:5173"));

	public List<String> getAllowedOrigins() {
		return List.copyOf(allowedOrigins);
	}

	public void setAllowedOrigins(List<String> allowedOrigins) {
		if (allowedOrigins == null || allowedOrigins.isEmpty()) {
			throw new IllegalArgumentException("At least one CORS origin is required");
		}
		this.allowedOrigins = allowedOrigins.stream().map(String::trim).map(this::validateOrigin).toList();
	}

	private String validateOrigin(String origin) {
		if (origin.isBlank() || origin.contains("*")) {
			throw new IllegalArgumentException("CORS origins must be explicit and cannot contain wildcards");
		}
		URI uri;
		try {
			uri = URI.create(origin);
		} catch (IllegalArgumentException exception) {
			throw new IllegalArgumentException("Invalid CORS origin: " + origin, exception);
		}
		if (!("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))
				|| uri.getHost() == null || uri.getUserInfo() != null || uri.getQuery() != null
				|| uri.getFragment() != null || (uri.getPath() != null && !uri.getPath().isEmpty())) {
			throw new IllegalArgumentException("CORS origin must contain only scheme, host and optional port: " + origin);
		}
		return origin;
	}
}
