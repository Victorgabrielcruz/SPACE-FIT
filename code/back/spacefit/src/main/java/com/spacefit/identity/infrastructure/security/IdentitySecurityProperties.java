package com.spacefit.identity.infrastructure.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

/**
 * Propriedades de configuração externa de segurança do módulo Identity, vinculadas ao prefixo
 * {@code spacefit.security}.
 *
 * <p>Atualmente controla exclusivamente a lista de origens (origins) permitidas para requisições
 * CORS, consumida por {@link IdentitySecurityConfiguration}. Por padrão, permite apenas a origem
 * de desenvolvimento do frontend local ({@code http://localhost:5173}). As origens configuradas
 * são validadas rigorosamente (sem coringas, apenas esquema/host/porta), reforçando uma política
 * restritiva de CORS.</p>
 */
@ConfigurationProperties(prefix = "spacefit.security")
public final class IdentitySecurityProperties {

	private List<String> allowedOrigins = new ArrayList<>(List.of("http://localhost:5173"));

	/**
	 * Retorna a lista de origens CORS atualmente permitidas.
	 *
	 * @return uma cópia imutável da lista de origens permitidas
	 */
	public List<String> getAllowedOrigins() {
		return List.copyOf(allowedOrigins);
	}

	/**
	 * Define a lista de origens CORS permitidas, validando cada uma delas.
	 *
	 * @param allowedOrigins lista de origens a ser configurada; deve conter ao menos um elemento
	 * @throws IllegalArgumentException se a lista for {@code null}, vazia, ou contiver alguma
	 *         origem inválida (veja {@link #validateOrigin(String)})
	 */
	public void setAllowedOrigins(List<String> allowedOrigins) {
		if (allowedOrigins == null || allowedOrigins.isEmpty()) {
			throw new IllegalArgumentException("At least one CORS origin is required");
		}
		this.allowedOrigins = allowedOrigins.stream().map(String::trim).map(this::validateOrigin).toList();
	}

	/**
	 * Valida que uma origem CORS é explícita e bem formada: não pode conter coringas, deve usar
	 * esquema {@code http} ou {@code https}, possuir host, e não conter informações de usuário,
	 * caminho, query string ou fragmento.
	 *
	 * @param origin origem a ser validada
	 * @return a própria origem, caso válida
	 * @throws IllegalArgumentException se a origem for vazia, contiver coringas, ou não atender
	 *         ao formato esperado de {@code esquema://host[:porta]}
	 */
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
