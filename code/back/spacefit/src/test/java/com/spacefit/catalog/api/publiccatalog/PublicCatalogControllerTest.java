package com.spacefit.catalog.api.publiccatalog;

import com.spacefit.catalog.api.common.CatalogExceptionHandler;
import com.spacefit.catalog.application.CategoryApplicationService;
import com.spacefit.catalog.application.ProductApplicationService;
import com.spacefit.catalog.application.model.CategoryView;
import com.spacefit.catalog.application.model.ImageView;
import com.spacefit.catalog.application.model.PageResult;
import com.spacefit.catalog.application.model.ProductView;
import com.spacefit.catalog.application.model.VariantView;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PublicCatalogControllerTest {

	private static final Instant NOW = Instant.parse("2026-09-03T12:00:00Z");
	private static final UUID PRODUCT_ID = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
	private static final UUID CATEGORY_ID = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
	private static final UUID ACTIVE_VARIANT_ID = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");
	private static final UUID INACTIVE_VARIANT_ID = UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd");

	@Test
	void publicProductNeverExposesCostInactiveVariantsOrInternalMetadata() throws Exception {
		ProductApplicationService products = mock(ProductApplicationService.class);
		CategoryApplicationService categories = mock(CategoryApplicationService.class);
		when(products.search(any(), any())).thenReturn(new PageResult<>(List.of(product(true)), 0, 20, 1));
		MockMvc mvc = mvc(categories, products);

		mvc.perform(get("/api/v1/products"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].id").value(PRODUCT_ID.toString()))
				.andExpect(jsonPath("$.content[0].variants.length()").value(1))
				.andExpect(jsonPath("$.content[0].variants[0].id").value(ACTIVE_VARIANT_ID.toString()))
				.andExpect(jsonPath("$.content[0].variants[0].price").value(80.00))
				.andExpect(jsonPath("$.content[0].variants[0].cost").doesNotExist())
				.andExpect(jsonPath("$.content[0].active").doesNotExist())
				.andExpect(jsonPath("$.content[0].createdAt").doesNotExist())
				.andExpect(jsonPath("$.content[0].version").doesNotExist());
	}

	@Test
	void publicDetailReturnsNotFoundForInactiveResources() throws Exception {
		ProductApplicationService products = mock(ProductApplicationService.class);
		CategoryApplicationService categories = mock(CategoryApplicationService.class);
		when(products.get(PRODUCT_ID)).thenReturn(product(false));
		when(categories.get(CATEGORY_ID)).thenReturn(
				new CategoryView(CATEGORY_ID, "Hidden", null, null, false, false, NOW, NOW));
		MockMvc mvc = mvc(categories, products);

		mvc.perform(get("/api/v1/products/{id}", PRODUCT_ID))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.error").value("CATALOG_RESOURCE_NOT_FOUND"));
		mvc.perform(get("/api/v1/categories/{id}", CATEGORY_ID))
				.andExpect(status().isNotFound());
	}

	@Test
	void rejectsInvalidPublicPaginationWithStandardError() throws Exception {
		MockMvc mvc = mvc(mock(CategoryApplicationService.class), mock(ProductApplicationService.class));

		mvc.perform(get("/api/v1/products?page=-1&size=101"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.correlationId").isNotEmpty());
	}

	private static MockMvc mvc(CategoryApplicationService categories, ProductApplicationService products) {
		return MockMvcBuilders.standaloneSetup(new PublicCatalogController(categories, products))
				.setControllerAdvice(new CatalogExceptionHandler(Clock.fixed(NOW, ZoneOffset.UTC))).build();
	}

	private static ProductView product(boolean active) {
		VariantView activeVariant = new VariantView(ACTIVE_VARIANT_ID, PRODUCT_ID, "SHIRT-BLK-M", "Black", "M",
				"789001", new BigDecimal("35.00"), null, true, 0);
		VariantView inactiveVariant = new VariantView(INACTIVE_VARIANT_ID, PRODUCT_ID, "SHIRT-BLK-L", "Black", "L",
				"789002", new BigDecimal("36.00"), new BigDecimal("85.00"), false, 0);
		return new ProductView(PRODUCT_ID, CATEGORY_ID, "Shirt", "Dry fit", "SpaceFit",
				new BigDecimal("100.00"), new BigDecimal("80.00"), active, true, NOW, NOW, 3,
				List.of(activeVariant, inactiveVariant),
				List.of(new ImageView(UUID.randomUUID(), PRODUCT_ID, "https://cdn.example/shirt.jpg", 0, true)));
	}
}
