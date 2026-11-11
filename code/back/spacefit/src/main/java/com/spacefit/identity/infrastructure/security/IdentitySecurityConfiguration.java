package com.spacefit.identity.infrastructure.security;

import com.spacefit.identity.api.common.CorrelationIdResolver;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.time.Duration;
import java.util.List;

import static org.springframework.security.config.Customizer.withDefaults;

/**
 * Configuração central de segurança HTTP do módulo Identity, responsável por montar a
 * {@link SecurityFilterChain} deny-by-default da API SPACE-FIT.
 *
 * <p>Habilita method security ({@link EnableMethodSecurity}) para autorização declarativa em
 * casos de uso, e as propriedades {@link IdentitySecurityProperties} (origens CORS permitidas).
 * A cadeia de filtros configurada aplica, entre outras medidas: proteção CSRF baseada em cookie
 * (padrão para SPAs com sessão server-side, já que não há tokens JWT), cabeçalhos de defesa em
 * profundidade contra clickjacking/MIME-sniffing/vazamento de referrer, sessão server-side via
 * Spring Session JDBC com proteção contra fixação de sessão (troca do id de sessão no login),
 * tratamento centralizado de falhas de autenticação/autorização (401 via
 * {@link IdentityAuthenticationEntryPoint} e 403 via {@link IdentityAccessDeniedHandler}) e uma
 * política de autorização explícita por rota, finalizando com {@code denyAll()} para qualquer
 * requisição não mapeada — reforçando a postura "deny by default" do sistema.</p>
 */
@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
@EnableConfigurationProperties(IdentitySecurityProperties.class)
public class IdentitySecurityConfiguration {

	/**
	 * Constrói a cadeia de filtros de segurança HTTP da API, configurando CORS, CSRF, cabeçalhos
	 * de segurança, política de sessão e regras de autorização por rota.
	 *
	 * @param http builder de configuração de segurança HTTP do Spring Security
	 * @param authenticationEntryPoint handler acionado quando uma requisição não autenticada
	 *        tenta acessar um recurso protegido
	 * @param accessDeniedHandler handler acionado quando um usuário autenticado não possui
	 *        autorização suficiente
	 * @param identityCorsConfigurationSource fonte de configuração de CORS usada pela API
	 * @return a {@link SecurityFilterChain} configurada para as rotas da API SPACE-FIT
	 * @throws Exception se ocorrer um erro ao construir a cadeia de filtros
	 */
	@Bean
	SecurityFilterChain identitySecurityFilterChain(HttpSecurity http,
			IdentityAuthenticationEntryPoint authenticationEntryPoint,
			IdentityAccessDeniedHandler accessDeniedHandler,
			CorsConfigurationSource identityCorsConfigurationSource) throws Exception {
		CookieCsrfTokenRepository csrfRepository = CookieCsrfTokenRepository.withHttpOnlyFalse();
		csrfRepository.setCookieName("XSRF-TOKEN");
		csrfRepository.setHeaderName("X-XSRF-TOKEN");
		csrfRepository.setCookiePath("/");
		CsrfTokenRequestAttributeHandler csrfHandler = new CsrfTokenRequestAttributeHandler();
		csrfHandler.setCsrfRequestAttributeName(CsrfToken.class.getName());

		http
				.cors(cors -> cors.configurationSource(identityCorsConfigurationSource))
				.csrf(csrf -> csrf
						.csrfTokenRepository(csrfRepository)
						.csrfTokenRequestHandler(csrfHandler)
						.ignoringRequestMatchers("/api/v1/payments/webhooks/mercado-pago"))
				// Defense-in-depth HTTP response headers: the API never renders HTML itself,
				// but these headers protect the browser context of the front-end apps that
				// consume it (clickjacking, MIME-sniffing, referrer leakage and, in case a
				// future XSS bug slips through, script/asset origins are still restricted).
				.headers(headers -> headers
						.frameOptions(frame -> frame.deny())
						.contentTypeOptions(withDefaults())
						.referrerPolicy(referrer -> referrer.policy(ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
						.permissionsPolicyHeader(permissions -> permissions
								.policy("camera=(), microphone=(), geolocation=(), payment=()"))
						.contentSecurityPolicy(csp -> csp.policyDirectives(
								"default-src 'none'; frame-ancestors 'none'; base-uri 'none'"))
						.httpStrictTransportSecurity(hsts -> hsts
								.includeSubDomains(true)
								.maxAgeInSeconds(Duration.ofDays(365).toSeconds())))
				.sessionManagement(session -> session
						.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
						.sessionFixation(fixation -> fixation.changeSessionId()))
				.requestCache(cache -> cache.disable())
				.formLogin(form -> form.disable())
				.httpBasic(basic -> basic.disable())
				.logout(logout -> logout.disable())
				.exceptionHandling(exceptions -> exceptions
						.authenticationEntryPoint(authenticationEntryPoint)
						.accessDeniedHandler(accessDeniedHandler))
				.authorizeHttpRequests(authorize -> authorize
						.requestMatchers(HttpMethod.GET, "/api/v1/auth/csrf").permitAll()
						.requestMatchers(HttpMethod.GET, "/api/v1/auth/session").permitAll()
						.requestMatchers(HttpMethod.GET, "/api/v1/auth/registrations/*").permitAll()
						.requestMatchers(HttpMethod.POST, "/api/v1/auth/register", "/api/v1/auth/login").permitAll()
						.requestMatchers(HttpMethod.POST, "/api/v1/newsletter/subscriptions").permitAll()
						.requestMatchers(HttpMethod.POST, "/api/v1/payments/webhooks/mercado-pago").permitAll()
						.requestMatchers(HttpMethod.GET, "/api/v1/catalog/**", "/api/v1/categories/**",
								"/api/v1/products/**", "/api/v1/storefront/home",
								"/api/v1/storefront-content/media/*/content").permitAll()
						.requestMatchers("/api/v1/auth/logout").authenticated()
						.requestMatchers("/api/v1/customers/**").authenticated()
						.requestMatchers("/api/v1/cart/**", "/api/v1/cart")
								.hasAuthority("CART_MANAGE_OWN")
						.requestMatchers(HttpMethod.POST, "/api/v1/checkout")
								.hasAuthority("ORDER_CREATE")
						.requestMatchers(HttpMethod.POST, "/api/v1/orders/*/payment-attempts")
								.hasAuthority("ORDER_CREATE")
                        .requestMatchers(HttpMethod.POST, "/api/v1/orders/*/cancellation",
                                "/api/v1/orders/*/cancellation/confirmation")
                                .hasAuthority("ORDER_CANCEL_OWN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/orders/*/cancellation")
                                .hasAuthority("ORDER_READ_OWN")
						.requestMatchers(HttpMethod.GET, "/api/v1/orders/*")
								.hasAuthority("ORDER_READ_OWN")
						// Negar criação administrativa antes da leitura/validação do corpo da requisição.
						.requestMatchers(HttpMethod.POST, "/api/v1/admin/products")
								.hasAuthority("PRODUCT_CREATE")
						.requestMatchers("/api/v1/admin/audit-logs/**").hasAuthority("AUDIT_READ")
						.requestMatchers("/api/v1/admin/users/**", "/api/v1/admin/roles/**")
								.hasAuthority("USER_MANAGE")
						.requestMatchers("/api/v1/admin/customers/**").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/v1/admin/orders/*/returns/*", "/api/v1/admin/orders/*/return-operations").hasAuthority("RETURN_READ_ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/v1/admin/orders/*/returns/*/review").hasAuthority("RETURN_REVIEW")
                        .requestMatchers(HttpMethod.POST, "/api/v1/admin/orders/*/returns/*/authorization").hasAuthority("RETURN_AUTHORIZE")
                        .requestMatchers(HttpMethod.POST, "/api/v1/admin/orders/*/returns/*/items/*/receipt").hasAuthority("RETURN_RECEIVE")
                        .requestMatchers(HttpMethod.POST, "/api/v1/admin/orders/*/returns/*/items/*/inspection").hasAuthority("RETURN_INSPECT")
                        .requestMatchers(HttpMethod.POST, "/api/v1/admin/orders/*/returns/*/items/*/resolution").hasAuthority("RETURN_RESOLVE")
                        .requestMatchers(HttpMethod.POST, "/api/v1/admin/orders/*/return-arrivals").hasAuthority("RETURN_REPORT_ARRIVAL")
						.requestMatchers("/api/v1/admin/**").authenticated()
						.anyRequest().denyAll());
		return http.build();
	}

	/**
	 * Constrói a fonte de configuração de CORS usada pelas rotas da API, restringindo as origens
	 * permitidas às configuradas em {@link IdentitySecurityProperties#getAllowedOrigins()}.
	 *
	 * @param properties propriedades de segurança contendo as origens CORS permitidas
	 * @return a fonte de configuração de CORS aplicada ao padrão de rota {@code /api/**}
	 */
	@Bean
	CorsConfigurationSource identityCorsConfigurationSource(IdentitySecurityProperties properties) {
		CorsConfiguration cors = new CorsConfiguration();
		cors.setAllowedOrigins(properties.getAllowedOrigins());
		cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		cors.setAllowedHeaders(List.of(HttpHeaders.CONTENT_TYPE, HttpHeaders.ACCEPT,
				"X-XSRF-TOKEN", CorrelationIdResolver.HEADER_NAME));
		cors.setExposedHeaders(List.of(CorrelationIdResolver.HEADER_NAME));
		cors.setAllowCredentials(true);
		cors.setMaxAge(Duration.ofHours(1));
		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/api/**", cors);
		return source;
	}
}
