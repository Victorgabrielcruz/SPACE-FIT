package com.spacefit.identity.infrastructure.security;

import com.spacefit.identity.application.port.UuidGenerator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringJUnitConfig(IdentitySecurityConfigurationTest.TestConfiguration.class)
@WebAppConfiguration
class IdentitySecurityConfigurationTest {

	private static final UUID CORRELATION_ID = UUID.fromString("f75cd0a6-b1fd-4d57-96a8-9215fe945645");

	private final MockMvc mvc;

	@Autowired
	IdentitySecurityConfigurationTest(WebApplicationContext context) {
		this.mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
	}

	@Test
	void exposesAnonymousSessionSoTheStorefrontCanDiscoverAuthenticationState() throws Exception {
		mvc.perform(get("/api/v1/auth/session").header("X-Correlation-ID", CORRELATION_ID))
				.andExpect(status().isOk());
	}

	@Test
	void allowsAuthenticatedRequestsToReachCustomerMethodSecurity() throws Exception {
		mvc.perform(get("/api/v1/customers/me").header("X-Correlation-ID", CORRELATION_ID))
				.andExpect(status().isUnauthorized());

		mvc.perform(get("/api/v1/customers/me").with(user("customer")))
				.andExpect(status().isOk());
	}

	@Test
	void protectsCartRoutesAtTheHttpBoundary() throws Exception {
		mvc.perform(get("/api/v1/cart").header("X-Correlation-ID", CORRELATION_ID))
				.andExpect(status().isUnauthorized());

		mvc.perform(get("/api/v1/cart").with(user("customer")))
				.andExpect(status().isForbidden());

		mvc.perform(get("/api/v1/cart").with(user("customer").authorities(
				new SimpleGrantedAuthority("CART_MANAGE_OWN"))))
				.andExpect(status().isOk());
	}

	@Test
	void orderPaymentRoutesRequireOwnPermissions() throws Exception {
		UUID orderId = UUID.randomUUID();
		mvc.perform(get("/api/v1/orders/{orderId}", orderId))
				.andExpect(status().isUnauthorized());
		mvc.perform(get("/api/v1/orders/{orderId}", orderId).with(user("customer")))
				.andExpect(status().isForbidden());
		mvc.perform(get("/api/v1/orders/{orderId}", orderId).with(user("customer")
				.authorities(new SimpleGrantedAuthority("ORDER_READ_OWN"))))
				.andExpect(status().isOk());
		mvc.perform(post("/api/v1/orders/{orderId}/payment-attempts", orderId).with(csrf())
				.with(user("customer").authorities(new SimpleGrantedAuthority("ORDER_READ_OWN"))))
				.andExpect(status().isForbidden());
		mvc.perform(post("/api/v1/orders/{orderId}/payment-attempts", orderId).with(csrf())
				.with(user("customer").authorities(new SimpleGrantedAuthority("ORDER_CREATE"))))
				.andExpect(status().isOk());
	}

	@Test
	void checkoutRequiresOrderCreateAndCsrf() throws Exception {
		mvc.perform(post("/api/v1/checkout"))
				.andExpect(status().isForbidden());
		mvc.perform(post("/api/v1/checkout").with(csrf()).with(user("customer")))
				.andExpect(status().isForbidden());
		mvc.perform(post("/api/v1/checkout").with(user("customer")
				.authorities(new SimpleGrantedAuthority("ORDER_CREATE"))))
				.andExpect(status().isForbidden());
		mvc.perform(post("/api/v1/checkout").with(csrf()).with(user("customer")
				.authorities(new SimpleGrantedAuthority("ORDER_CREATE"))))
				.andExpect(status().isOk());
	}

	@Test
	void allowsPublicCatalogReadsWithoutAuthentication() throws Exception {
		mvc.perform(get("/api/v1/products"))
				.andExpect(status().isOk());
		mvc.perform(get("/api/v1/products/new-arrivals"))
				.andExpect(status().isOk());
	}

	@Test
	void allowsNewsletterSignupOnlyWithCsrfAndKeepsSubscriberReadsPrivate() throws Exception {
		mvc.perform(post("/api/v1/newsletter/subscriptions")).andExpect(status().isForbidden());
		mvc.perform(post("/api/v1/newsletter/subscriptions").with(csrf())).andExpect(status().isOk());
		mvc.perform(get("/api/v1/newsletter/subscriptions")).andExpect(status().isUnauthorized());
	}

	@Test
	void allowsOnlyTheWebhookPostWithoutSessionOrCsrf() throws Exception {
		mvc.perform(post("/api/v1/payments/webhooks/mercado-pago"))
				.andExpect(status().isOk());
		mvc.perform(get("/api/v1/payments/webhooks/mercado-pago"))
				.andExpect(status().isUnauthorized());
		mvc.perform(get("/api/v1/payments/webhooks/mercado-pago").with(user("customer")))
				.andExpect(status().isForbidden());
		mvc.perform(post("/api/v1/payments/webhooks/other"))
				.andExpect(status().isForbidden());
	}

	@Test
	void deniesUnknownRoutesByDefault() throws Exception {
		mvc.perform(get("/not-explicitly-allowed").with(user("owner")))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.error").value("ACCESS_DENIED"));
	}

	@Test
	void appliesHardenedSecurityHeaders() throws Exception {
		mvc.perform(get("/api/v1/products"))
				.andExpect(status().isOk())
				.andExpect(header().string("X-Frame-Options", "DENY"))
				.andExpect(header().string("X-Content-Type-Options", "nosniff"))
				.andExpect(header().string("Referrer-Policy", "strict-origin-when-cross-origin"))
				.andExpect(header().string("Permissions-Policy",
						"camera=(), microphone=(), geolocation=(), payment=()"))
				.andExpect(header().string("Content-Security-Policy",
						"default-src 'none'; frame-ancestors 'none'; base-uri 'none'"));
	}

	@Test
	void enforcesCsrfEvenOnPublicLogin() throws Exception {
		mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON))
				.andExpect(status().isForbidden());

		mvc.perform(post("/api/v1/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON))
				.andExpect(status().isOk());
	}

	@Test
	void exposesTheCsrfTokenThroughTheExpectedCookie() throws Exception {
		mvc.perform(get("/api/v1/auth/csrf"))
				.andExpect(status().isOk())
				.andExpect(header().string("Set-Cookie", org.hamcrest.Matchers.containsString("XSRF-TOKEN=")))
				.andExpect(header().string("Set-Cookie", org.hamcrest.Matchers.containsString("Path=/")));
	}

	@Test
	void requiresTheSpecificAdministrativePermission() throws Exception {
		mvc.perform(get("/api/v1/admin/users")
				.with(user("customer").authorities(new SimpleGrantedAuthority("CATALOG_READ"))))
				.andExpect(status().isForbidden());

		mvc.perform(get("/api/v1/admin/users")
				.with(user("owner").authorities(new SimpleGrantedAuthority("USER_MANAGE"))))
				.andExpect(status().isOk());

		mvc.perform(get("/api/v1/admin/audit-logs")
				.with(user("manager").authorities(new SimpleGrantedAuthority("USER_MANAGE"))))
				.andExpect(status().isForbidden());

		mvc.perform(get("/api/v1/admin/audit-logs")
				.with(user("auditor").authorities(new SimpleGrantedAuthority("AUDIT_READ"))))
				.andExpect(status().isOk());
	}

	@Test
	void rejectsCustomerProductCreationBeforeParsingTheBody() throws Exception {
		mvc.perform(post("/api/v1/admin/products").with(csrf())
				.with(user("customer").authorities(new SimpleGrantedAuthority("CATALOG_READ")))
				.contentType(MediaType.APPLICATION_JSON).content("{invalid-json"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.error").value("ACCESS_DENIED"));

		mvc.perform(post("/api/v1/admin/products").with(csrf())
				.with(user("owner").authorities(new SimpleGrantedAuthority("PRODUCT_CREATE"))))
				.andExpect(status().isOk());
	}

	@Test
	void acceptsOnlyConfiguredCorsOrigins() throws Exception {
		mvc.perform(options("/api/v1/auth/login")
				.header("Origin", "http://localhost:5173")
				.header("Access-Control-Request-Method", "POST")
				.header("Access-Control-Request-Headers", "content-type,x-xsrf-token"))
				.andExpect(status().isOk())
				.andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
				.andExpect(header().string("Access-Control-Allow-Credentials", "true"));

		mvc.perform(options("/api/v1/auth/login")
				.header("Origin", "https://attacker.example")
				.header("Access-Control-Request-Method", "POST"))
				.andExpect(status().isForbidden());
	}

	@Test
	void rejectsWildcardCorsConfiguration() {
		IdentitySecurityProperties properties = new IdentitySecurityProperties();
		assertThrows(IllegalArgumentException.class, () -> properties.setAllowedOrigins(List.of("*")));
		assertThrows(IllegalArgumentException.class,
				() -> properties.setAllowedOrigins(List.of("https://*.spacefit.example")));
	}

	@Configuration(proxyBeanMethods = false)
	@EnableWebMvc
	@EnableWebSecurity
	@Import({IdentitySecurityConfiguration.class, IdentityAuthenticationEntryPoint.class,
			IdentityAccessDeniedHandler.class, IdentitySecurityErrorWriter.class, TestController.class})
	static class TestConfiguration {

		@Bean
		Clock clock() {
			return Clock.fixed(Instant.parse("2026-09-02T15:00:00Z"), ZoneOffset.UTC);
		}

		@Bean
		UuidGenerator uuidGenerator() {
			return () -> CORRELATION_ID;
		}

		@Bean
		ObjectMapper objectMapper() {
			return new ObjectMapper();
		}
	}

	@RestController
	static class TestController {

		@GetMapping("/api/v1/auth/csrf")
		String csrf(CsrfToken token) {
			return token.getToken();
		}

		@PostMapping("/api/v1/auth/login")
		String login() {
			return "ok";
		}

		@PostMapping("/api/v1/newsletter/subscriptions")
		String newsletter() {
			return "ok";
		}

		@PostMapping("/api/v1/payments/webhooks/mercado-pago")
		String webhook() {
			return "ok";
		}

		@GetMapping("/api/v1/auth/session")
		String session() {
			return "ok";
		}

		@GetMapping("/api/v1/customers/me")
		String customerProfile() {
			return "ok";
		}

		@GetMapping("/api/v1/cart")
		String cart() {
			return "ok";
		}

		@GetMapping("/api/v1/orders/{orderId}")
		String order() { return "ok"; }

		@PostMapping("/api/v1/orders/{orderId}/payment-attempts")
		String orderPaymentAttempt() { return "ok"; }

		@PostMapping("/api/v1/checkout")
		String checkout() { return "ok"; }

		@GetMapping("/api/v1/products")
		String publicProducts() {
			return "ok";
		}

		@GetMapping("/api/v1/products/new-arrivals")
		String publicNewArrivals() {
			return "ok";
		}

		@GetMapping("/api/v1/admin/users")
		@PreAuthorize("hasAuthority('USER_MANAGE')")
		String users() {
			return "ok";
		}

		@PostMapping("/api/v1/admin/products")
		String createProduct() {
			return "ok";
		}

		@GetMapping("/api/v1/admin/audit-logs")
		@PreAuthorize("hasAuthority('AUDIT_READ')")
		String auditLogs() {
			return "ok";
		}

		@GetMapping("/not-explicitly-allowed")
		String blocked() {
			return "should never be reached";
		}
	}
}
