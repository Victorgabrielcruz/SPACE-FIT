package com.spacefit.identity.infrastructure.security;

import com.spacefit.catalog.api.admin.AdminProductController;
import com.spacefit.catalog.api.common.CatalogExceptionHandler;
import com.spacefit.catalog.application.CatalogQueryService;
import com.spacefit.catalog.application.ProductApplicationService;
import com.spacefit.catalog.domain.DomainValidationException;
import com.spacefit.identity.application.port.UuidGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringJUnitConfig(CatalogProductCreateContractTest.TestConfiguration.class)
@WebAppConfiguration
class CatalogProductCreateContractTest {

	private static final String CREATE_PRODUCT = "/api/v1/admin/products";
	private static final String VALID_PRODUCT = """
			{"categoryId":"4b57e4a8-d8be-4dc4-bbf6-e4ebd5a79a43","name":"Camiseta",
			 "price":99.90,"variants":[{"sku":"CAM-P-M","color":"Preto","size":"M","cost":30.00}]}
			""";
	private static final String INVALID_PRODUCT = """
			{"categoryId":"4b57e4a8-d8be-4dc4-bbf6-e4ebd5a79a43","name":" ",
			 "price":99.90,"variants":[{"sku":"CAM-P-M","color":"Preto","size":"M","cost":30.00}]}
			""";

	private final MockMvc mvc;
	private final ProductApplicationService products = TestConfiguration.PRODUCTS;

	@Autowired
	CatalogProductCreateContractTest(WebApplicationContext context) {
		mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
	}

	@BeforeEach
	void resetProducts() {
		reset(products);
	}

	@Test
	void unauthenticatedRequestIsRejectedBeforeParsing() throws Exception {
		mvc.perform(post(CREATE_PRODUCT).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{invalid-json"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));
		verifyNoInteractions(products);
	}

	@Test
	void customerCannotBypassAuthorizationWithValidOrInvalidPayload() throws Exception {
		for (String body : new String[] {VALID_PRODUCT, INVALID_PRODUCT, "{invalid-json"}) {
			mvc.perform(post(CREATE_PRODUCT).with(csrf())
					.with(user("customer").authorities(new SimpleGrantedAuthority("CATALOG_READ")))
					.contentType(MediaType.APPLICATION_JSON).content(body))
					.andExpect(status().isForbidden())
					.andExpect(jsonPath("$.error").value("ACCESS_DENIED"))
					.andExpect(jsonPath("$.fieldErrors").isEmpty())
					.andExpect(header().string("Cache-Control", "no-store"));
		}
		verifyNoInteractions(products);
	}

	@Test
	void authorizedMalformedAndInvalidRequestsFailBeforeDomainWrite() throws Exception {
		mvc.perform(post(CREATE_PRODUCT).with(csrf())
				.with(user("owner").authorities(new SimpleGrantedAuthority("PRODUCT_CREATE")))
				.contentType(MediaType.APPLICATION_JSON).content("{invalid-json"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("INVALID_REQUEST"));

		mvc.perform(post(CREATE_PRODUCT).with(csrf())
				.with(user("owner").authorities(new SimpleGrantedAuthority("PRODUCT_CREATE")))
				.contentType(MediaType.APPLICATION_JSON).content(INVALID_PRODUCT))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("VALIDATION_ERROR"));
		verifyNoInteractions(products);
	}

	@Test
	void authorizedValidRequestCanReachDomainRules() throws Exception {
		when(products.create(any())).thenThrow(new DomainValidationException("Invalid product state"));

		mvc.perform(post(CREATE_PRODUCT).with(csrf())
				.with(user("owner").authorities(new SimpleGrantedAuthority("PRODUCT_CREATE")))
				.contentType(MediaType.APPLICATION_JSON).content(VALID_PRODUCT))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("VALIDATION_ERROR"));
		verify(products).create(any());
	}

	@Test
	void missingCsrfIsRejectedBeforeProductWrite() throws Exception {
		mvc.perform(post(CREATE_PRODUCT)
				.with(user("owner").authorities(new SimpleGrantedAuthority("PRODUCT_CREATE")))
				.contentType(MediaType.APPLICATION_JSON).content(VALID_PRODUCT))
				.andExpect(status().isForbidden());
		verifyNoInteractions(products);
	}

	@Configuration(proxyBeanMethods = false)
	@EnableWebMvc
	@EnableWebSecurity
	@Import({IdentitySecurityConfiguration.class, IdentityAuthenticationEntryPoint.class,
			IdentityAccessDeniedHandler.class, IdentitySecurityErrorWriter.class,
			AdminProductController.class, CatalogExceptionHandler.class})
	static class TestConfiguration {
		static final ProductApplicationService PRODUCTS = mock(ProductApplicationService.class);

		@Bean
		ProductApplicationService productApplicationService() {
			return PRODUCTS;
		}

		@Bean
		CatalogQueryService catalogQueryService() {
			return mock(CatalogQueryService.class);
		}

		@Bean
		Clock clock() {
			return Clock.fixed(Instant.parse("2026-09-25T15:00:00Z"), ZoneOffset.UTC);
		}

		@Bean
		UuidGenerator uuidGenerator() {
			return () -> UUID.fromString("f75cd0a6-b1fd-4d57-96a8-9215fe945645");
		}

		@Bean
		ObjectMapper objectMapper() {
			return new ObjectMapper();
		}
	}
}
