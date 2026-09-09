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
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.time.Duration;
import java.util.List;

@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
@EnableConfigurationProperties(IdentitySecurityProperties.class)
public class IdentitySecurityConfiguration {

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
						.csrfTokenRequestHandler(csrfHandler))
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
						.requestMatchers(HttpMethod.GET, "/api/v1/auth/registrations/*").permitAll()
						.requestMatchers(HttpMethod.POST, "/api/v1/auth/register", "/api/v1/auth/login").permitAll()
						.requestMatchers(HttpMethod.GET, "/api/v1/catalog/**", "/api/v1/categories/**",
								"/api/v1/products/**", "/api/v1/storefront/home",
								"/api/v1/storefront-content/media/*/content").permitAll()
						.requestMatchers("/api/v1/auth/session", "/api/v1/auth/logout").authenticated()
						.requestMatchers("/api/v1/customers/**").authenticated()
						.requestMatchers("/api/v1/cart/**", "/api/v1/cart")
								.hasAuthority("CART_MANAGE_OWN")
						.requestMatchers("/api/v1/admin/audit-logs/**").hasAuthority("AUDIT_READ")
						.requestMatchers("/api/v1/admin/users/**", "/api/v1/admin/roles/**")
								.hasAuthority("USER_MANAGE")
						.requestMatchers("/api/v1/admin/customers/**").authenticated()
						.requestMatchers("/api/v1/admin/**").authenticated()
						.anyRequest().denyAll());
		return http.build();
	}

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
