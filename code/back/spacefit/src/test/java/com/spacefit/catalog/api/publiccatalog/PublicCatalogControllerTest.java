package com.spacefit.catalog.api.publiccatalog;

import com.spacefit.catalog.CatalogStorefrontApi;
import com.spacefit.catalog.NewArrivalsSelectionWindow;
import com.spacefit.catalog.NewArrivalsView;
import com.spacefit.catalog.StorefrontImageView;
import com.spacefit.catalog.StorefrontProductView;
import com.spacefit.catalog.StorefrontVariantView;
import com.spacefit.catalog.api.common.CatalogExceptionHandler;
import com.spacefit.catalog.application.CategoryApplicationService;
import com.spacefit.catalog.application.ProductApplicationService;
import com.spacefit.catalog.application.model.CategoryView;
import com.spacefit.catalog.application.model.CatalogColorCount;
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
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.verify;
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
	void publicDetailIncludesOnlyTheAvailableQuantityForEachVariant() throws Exception {
		ProductApplicationService products = mock(ProductApplicationService.class);
		when(products.getPublic(PRODUCT_ID)).thenReturn(product(true));
		when(products.getPublicAvailableQuantities(PRODUCT_ID)).thenReturn(Map.of(ACTIVE_VARIANT_ID, 4L));

		mvc(mock(CategoryApplicationService.class), products, mock(CatalogStorefrontApi.class))
				.perform(get("/api/v1/products/{id}", PRODUCT_ID))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.variants.length()").value(1))
				.andExpect(jsonPath("$.variants[0].availableQuantity").value(4))
				.andExpect(jsonPath("$.variants[0].reservedQuantity").doesNotExist());
	}

	@Test
	void publicProductNeverExposesCostInactiveVariantsOrInternalMetadata() throws Exception {
		ProductApplicationService products = mock(ProductApplicationService.class);
		CategoryApplicationService categories = mock(CategoryApplicationService.class);
		when(products.searchPublic(any(), any(), any(), any()))
				.thenReturn(new PageResult<>(List.of(product(true)), 0, 20, 1));
		MockMvc mvc = mvc(categories, products, mock(CatalogStorefrontApi.class));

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
	void facetsReturnPublishedCategoriesAndColorsWithProductCounts() throws Exception {
		ProductApplicationService products = mock(ProductApplicationService.class);
		CategoryApplicationService categories = mock(CategoryApplicationService.class);
		CategoryView category = new CategoryView(CATEGORY_ID, "Leggings", null, null, null, null,
				0, "/categoria/leggings", 7, 5, true, true, NOW, NOW);
		when(categories.list(true)).thenReturn(List.of(category));
		when(products.getPublicColorFacets(List.of(CATEGORY_ID)))
				.thenReturn(List.of(new CatalogColorCount("Preto", 4)));

		mvc(categories, products, mock(CatalogStorefrontApi.class))
				.perform(get("/api/v1/products/facets"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.categories[0].name").value("Leggings"))
				.andExpect(jsonPath("$.categories[0].publicPath").value("/categoria/leggings"))
				.andExpect(jsonPath("$.categories[0].productCount").value(5))
				.andExpect(jsonPath("$.colors[0].value").value("Preto"))
				.andExpect(jsonPath("$.colors[0].productCount").value(4));
	}

	@Test
	void publicDetailReturnsNotFoundForInactiveResources() throws Exception {
		ProductApplicationService products = mock(ProductApplicationService.class);
		CategoryApplicationService categories = mock(CategoryApplicationService.class);
		when(products.getPublic(PRODUCT_ID)).thenReturn(product(false));
		when(categories.get(CATEGORY_ID)).thenReturn(
				new CategoryView(CATEGORY_ID, "Hidden", null, null, false, false, NOW, NOW));
		MockMvc mvc = mvc(categories, products, mock(CatalogStorefrontApi.class));

		mvc.perform(get("/api/v1/products/{id}", PRODUCT_ID))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.error").value("CATALOG_RESOURCE_NOT_FOUND"));
		mvc.perform(get("/api/v1/categories/{id}", CATEGORY_ID))
				.andExpect(status().isNotFound());
	}

	@Test
	void rejectsInvalidPublicPaginationWithStandardError() throws Exception {
		MockMvc mvc = mvc(mock(CategoryApplicationService.class), mock(ProductApplicationService.class),
				mock(CatalogStorefrontApi.class));

		mvc.perform(get("/api/v1/products?page=-1&size=101"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.correlationId").isNotEmpty());
	}

	@Test
	void newArrivalsUsesDefaultLimitFixedClockAndServerControlledPresentation() throws Exception {
		CatalogStorefrontApi storefront = mock(CatalogStorefrontApi.class);
		when(storefront.getNewArrivals(anyInt(), any())).thenReturn(newArrivals());
		MockMvc mvc = mvc(mock(CategoryApplicationService.class), mock(ProductApplicationService.class), storefront);

		mvc.perform(get("/api/v1/products/new-arrivals?title=Other&selectionWindow=LATEST"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.title").value("Lançamentos da Semana"))
				.andExpect(jsonPath("$.selectionWindow").value("LAST_7_DAYS"))
				.andExpect(jsonPath("$.products.length()").value(1))
				.andExpect(jsonPath("$.products[0].variants.length()").value(1))
				.andExpect(jsonPath("$.products[0].variants[0].price").value(80.00))
				.andExpect(jsonPath("$.products[0].cost").doesNotExist())
				.andExpect(jsonPath("$.products[0].active").doesNotExist())
				.andExpect(jsonPath("$.products[0].createdAt").doesNotExist())
				.andExpect(jsonPath("$.products[0].variants[0].reservedQuantity").doesNotExist());
		verify(storefront).getNewArrivals(8, NOW);
	}

	@Test
	void newArrivalsAcceptsBoundaryLimitsAndRejectsValuesOutsideThem() throws Exception {
		CatalogStorefrontApi storefront = mock(CatalogStorefrontApi.class);
		when(storefront.getNewArrivals(anyInt(), any())).thenReturn(newArrivals());
		MockMvc mvc = mvc(mock(CategoryApplicationService.class), mock(ProductApplicationService.class), storefront);

		mvc.perform(get("/api/v1/products/new-arrivals?limit=1")).andExpect(status().isOk());
		mvc.perform(get("/api/v1/products/new-arrivals?limit=24")).andExpect(status().isOk());
		mvc.perform(get("/api/v1/products/new-arrivals?limit=0")).andExpect(status().isBadRequest());
		mvc.perform(get("/api/v1/products/new-arrivals?limit=-1")).andExpect(status().isBadRequest());
		mvc.perform(get("/api/v1/products/new-arrivals?limit=25")).andExpect(status().isBadRequest());
	}

	@Test
	void newArrivalsReturnsOkWithAnEmptyProductList() throws Exception {
		CatalogStorefrontApi storefront = mock(CatalogStorefrontApi.class);
		when(storefront.getNewArrivals(8, NOW)).thenReturn(new NewArrivalsView(
				NewArrivalsSelectionWindow.LATEST.title(), NewArrivalsSelectionWindow.LATEST, List.of()));
		MockMvc mvc = mvc(mock(CategoryApplicationService.class), mock(ProductApplicationService.class), storefront);

		mvc.perform(get("/api/v1/products/new-arrivals"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.selectionWindow").value("LATEST"))
				.andExpect(jsonPath("$.products").isEmpty());
	}

	private static MockMvc mvc(CategoryApplicationService categories, ProductApplicationService products,
			CatalogStorefrontApi storefront) {
		return MockMvcBuilders.standaloneSetup(new PublicCatalogController(categories, products, storefront,
				Clock.fixed(NOW, ZoneOffset.UTC)))
				.setControllerAdvice(new CatalogExceptionHandler(Clock.fixed(NOW, ZoneOffset.UTC))).build();
	}

	private static NewArrivalsView newArrivals() {
		StorefrontVariantView variant = new StorefrontVariantView(ACTIVE_VARIANT_ID, "SHIRT-BLK-M",
				"Black", "M", "789001", new BigDecimal("80.00"));
		StorefrontProductView product = new StorefrontProductView(PRODUCT_ID, CATEGORY_ID, "Shirt", "Dry fit",
				"SpaceFit", new BigDecimal("100.00"), new BigDecimal("80.00"), true, List.of("fitness"),
				List.of(variant), List.of(new StorefrontImageView(UUID.randomUUID(),
						"https://cdn.example/shirt.jpg", 0, true)));
		return new NewArrivalsView("Lançamentos da Semana", NewArrivalsSelectionWindow.LAST_7_DAYS,
				List.of(product));
	}

	private static ProductView product(boolean active) {
		VariantView activeVariant = new VariantView(ACTIVE_VARIANT_ID, PRODUCT_ID, "SHIRT-BLK-M", "Black", "M",
				"789001", new BigDecimal("35.00"), null, true, true, 0);
		VariantView inactiveVariant = new VariantView(INACTIVE_VARIANT_ID, PRODUCT_ID, "SHIRT-BLK-L", "Black", "L",
				"789002", new BigDecimal("36.00"), new BigDecimal("85.00"), false, false, 0);
		return new ProductView(PRODUCT_ID, CATEGORY_ID, "Shirt", "Dry fit", "SpaceFit",
				new BigDecimal("100.00"), new BigDecimal("80.00"), active, true, NOW, NOW, 3,
				List.of(activeVariant, inactiveVariant),
				List.of(new ImageView(UUID.randomUUID(), PRODUCT_ID, "https://cdn.example/shirt.jpg", 0, true)));
	}
}
