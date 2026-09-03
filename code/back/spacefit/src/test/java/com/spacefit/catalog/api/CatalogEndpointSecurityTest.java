package com.spacefit.catalog.api;

import com.spacefit.catalog.api.admin.AdminProductController;
import com.spacefit.catalog.api.admin.AdminStockController;
import com.spacefit.catalog.application.CatalogQueryService;
import com.spacefit.catalog.application.InventoryApplicationService;
import com.spacefit.catalog.application.ProductApplicationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringJUnitConfig(CatalogEndpointSecurityTest.TestConfiguration.class)
@WebAppConfiguration
class CatalogEndpointSecurityTest {

	private final MockMvc mvc;
	private final ProductApplicationService products;
	private final InventoryApplicationService inventory;

	@Autowired
	CatalogEndpointSecurityTest(WebApplicationContext context, ProductApplicationService products,
			InventoryApplicationService inventory) {
		this.mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
		this.products = products;
		this.inventory = inventory;
	}

	@Test
	void customerCannotCreateProducts() throws Exception {
		String body = """
				{"categoryId":"4b57e4a8-d8be-4dc4-bbf6-e4ebd5a79a43","name":"Camiseta",
				 "price":99.90,"variants":[{"sku":"CAM-P-M","color":"Preto","size":"M","cost":30.00}]}
				""";

		mvc.perform(post("/api/v1/admin/products").with(csrf()).with(customer())
				.contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isForbidden());
		verifyNoInteractions(products);
	}

	@Test
	void customerCannotCreateStockMovementsOrAdjustments() throws Exception {
		String movement = """
				{"productVariantId":"4b57e4a8-d8be-4dc4-bbf6-e4ebd5a79a43",
				 "type":"ENTRY","quantity":10}
				""";
		String adjustment = """
				{"productVariantId":"4b57e4a8-d8be-4dc4-bbf6-e4ebd5a79a43",
				 "targetQuantity":10,"reason":"Contagem fisica"}
				""";

		mvc.perform(post("/api/v1/admin/stock/movements").with(csrf()).with(customer())
				.contentType(MediaType.APPLICATION_JSON).content(movement))
				.andExpect(status().isForbidden());
		mvc.perform(post("/api/v1/admin/stock/adjustments").with(csrf()).with(customer())
				.contentType(MediaType.APPLICATION_JSON).content(adjustment))
				.andExpect(status().isForbidden());
		verifyNoInteractions(inventory);
	}

	private static RequestPostProcessor customer() {
		return user("customer").authorities(new SimpleGrantedAuthority("CATALOG_READ"));
	}

	@Configuration(proxyBeanMethods = false)
	@EnableWebMvc
	@EnableWebSecurity
	@EnableMethodSecurity
	@Import({AdminProductController.class, AdminStockController.class})
	static class TestConfiguration {

		@Bean
		SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
			http.authorizeHttpRequests(authorize -> authorize.anyRequest().authenticated());
			return http.build();
		}

		@Bean ProductApplicationService productApplicationService() { return mock(ProductApplicationService.class); }
		@Bean InventoryApplicationService inventoryApplicationService() { return mock(InventoryApplicationService.class); }
		@Bean CatalogQueryService catalogQueryService() { return mock(CatalogQueryService.class); }
	}
}
