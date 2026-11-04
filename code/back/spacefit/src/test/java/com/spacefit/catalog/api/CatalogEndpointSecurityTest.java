package com.spacefit.catalog.api;

import com.spacefit.catalog.api.admin.AdminProductController;
import com.spacefit.catalog.api.admin.AdminStockController;
import com.spacefit.catalog.application.CatalogQueryService;
import com.spacefit.catalog.application.InventoryApplicationService;
import com.spacefit.catalog.application.InventoryQueryService;
import com.spacefit.catalog.application.ProductApplicationService;
import com.spacefit.catalog.application.model.MovementView;
import com.spacefit.catalog.domain.stock.StockMovementType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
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

import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.clearInvocations;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringJUnitConfig(CatalogEndpointSecurityTest.TestConfiguration.class)
@WebAppConfiguration
class CatalogEndpointSecurityTest {
    @Test
    void genericAdminCannotForgeProtectedCausalEffectsEvenWithAllStockAuthorities() throws Exception {
        for(String type:java.util.List.of("RETURN","ONLINE_SALE_REVERSAL","EXCHANGE_FULFILLMENT")) {
            String body="""
                    {"requestId":"%s","expectedUpdatedAt":"2026-11-04T10:00:00Z","productVariantId":"%s",
                    "type":"%s","quantity":1,"referenceType":"RETURN_ITEM","referenceId":"%s","reason":"forged"}
                    """.formatted(UUID.randomUUID(),VARIANT_ID,type,UUID.randomUUID());
            mvc.perform(post("/api/v1/admin/stock/movements").with(csrf())
                    .with(user("operator").authorities(new SimpleGrantedAuthority("STOCK_ENTRY"),
                            new SimpleGrantedAuthority("STOCK_EXIT"),new SimpleGrantedAuthority("STOCK_ADJUST")))
                    .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isForbidden());
        }
        verifyNoInteractions(inventory);
    }
	private static final java.util.UUID VARIANT_ID = java.util.UUID.fromString("4b57e4a8-d8be-4dc4-bbf6-e4ebd5a79a43");

	private final MockMvc mvc;
	private final ProductApplicationService products;
	private final InventoryApplicationService inventory;

	@Autowired
	CatalogEndpointSecurityTest(WebApplicationContext context) {
		this.mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
		this.products = TestConfiguration.PRODUCTS;
		this.inventory = TestConfiguration.INVENTORY;
	}

	@BeforeEach
	void resetMocks() {
		clearInvocations(products, inventory);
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
	void authorizedUserStillReceivesBadRequestForMalformedProductJson() throws Exception {
		mvc.perform(post("/api/v1/admin/products").with(csrf())
				.with(user("owner").authorities(new SimpleGrantedAuthority("PRODUCT_CREATE")))
				.contentType(MediaType.APPLICATION_JSON).content("{invalid-json"))
				.andExpect(status().isBadRequest());
		verifyNoInteractions(products);
	}

	@Test
	void customerCannotCreateStockMovementsOrAdjustments() throws Exception {
		String movement = """
				{"requestId":"9a5f02fd-2938-4ee7-8929-d28133fa18a1","expectedUpdatedAt":"2026-09-08T10:00:00Z",
				 "productVariantId":"4b57e4a8-d8be-4dc4-bbf6-e4ebd5a79a43",
				 "type":"ENTRY","quantity":10}
				""";
		String adjustment = """
				{"requestId":"9a5f02fd-2938-4ee7-8929-d28133fa18a2","expectedUpdatedAt":"2026-09-08T10:00:00Z",
				 "productVariantId":"4b57e4a8-d8be-4dc4-bbf6-e4ebd5a79a43",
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

	@Test
	void ownerWithStockAdjustPermissionCanAdjustStock() throws Exception {
		UUID movementId = UUID.randomUUID();
		UUID requestId = UUID.fromString("9a5f02fd-2938-4ee7-8929-d28133fa18a2");
		java.time.Instant expected = java.time.Instant.parse("2026-09-08T10:00:00Z");
		when(inventory.adjust(requestId, expected, VARIANT_ID, 10, "Contagem fisica")).thenReturn(new MovementView(
				movementId, VARIANT_ID, StockMovementType.ADJUSTMENT, 10, 0, 10, 0, 0,
				null, null, "Contagem fisica", UUID.randomUUID(), java.time.Instant.now()));
		String adjustment = """
				{"requestId":"9a5f02fd-2938-4ee7-8929-d28133fa18a2","expectedUpdatedAt":"2026-09-08T10:00:00Z",
				 "productVariantId":"4b57e4a8-d8be-4dc4-bbf6-e4ebd5a79a43",
				 "targetQuantity":10,"reason":"Contagem fisica"}
				""";

		mvc.perform(post("/api/v1/admin/stock/adjustments").with(csrf())
				.with(user("owner").authorities(new SimpleGrantedAuthority("STOCK_ADJUST")))
				.contentType(MediaType.APPLICATION_JSON).content(adjustment))
				.andExpect(status().isCreated());
		verify(inventory).adjust(requestId, expected, VARIANT_ID, 10, "Contagem fisica");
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
		static final ProductApplicationService PRODUCTS = mock(ProductApplicationService.class);
		static final InventoryApplicationService INVENTORY = mock(InventoryApplicationService.class);

		@Bean
		SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
			http.authorizeHttpRequests(authorize -> authorize.anyRequest().authenticated());
			return http.build();
		}

		@Bean ProductApplicationService productApplicationService() { return PRODUCTS; }
		@Bean InventoryApplicationService inventoryApplicationService() { return INVENTORY; }
		@Bean InventoryQueryService inventoryQueryService() { return mock(InventoryQueryService.class); }
		@Bean CatalogQueryService catalogQueryService() { return mock(CatalogQueryService.class); }
	}
}
