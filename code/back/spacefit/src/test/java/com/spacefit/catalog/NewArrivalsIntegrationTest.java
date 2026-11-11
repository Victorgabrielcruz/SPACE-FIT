package com.spacefit.catalog;

import com.spacefit.messaging.BusinessMessagePublisher;
import com.spacefit.shared.AuditApi;
import com.spacefit.shared.CorrelationContext;
import com.spacefit.shared.CurrentActor;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers(disabledWithoutDocker = true)
@ApplicationModuleTest
@Transactional
class NewArrivalsIntegrationTest {

	private static final Instant NOW = Instant.parse("2026-09-08T15:00:00Z");

	@Container
	@ServiceConnection
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
			.withDatabaseName("spacefit_new_arrivals_test")
			.withUsername("spacefit")
			.withPassword("spacefit_test");

	@DynamicPropertySource
	static void databaseProperties(DynamicPropertyRegistry registry) {
		registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
		registry.add("spring.jpa.properties.hibernate.generate_statistics", () -> "true");
		registry.add("spring.flyway.locations",
				() -> "classpath:db/migration/catalog,classpath:db/migration/order");
	}

	@MockitoBean CancellationStockAuthority cancellationStockAuthority;
	@MockitoBean CurrentActor currentActor;
	@MockitoBean CorrelationContext httpCorrelations;
	@MockitoBean AuditApi audit;
	@MockitoBean BusinessMessagePublisher messages;

	@Autowired CatalogStorefrontApi storefront;
	@Autowired JdbcTemplate jdbc;
	@Autowired EntityManagerFactory entityManagerFactory;

	@Test
	void includesTheExactSevenDayBoundaryAndOrdersByCreationThenId() {
		UUID categoryId = category(true, null);
		UUID olderBoundary = id(9);
		UUID newer = id(8);
		UUID tiedFirst = id(1);
		UUID tiedSecond = id(2);
		product(olderBoundary, categoryId, NOW.minus(7, ChronoUnit.DAYS), true, true, 1, 0);
		product(id(10), categoryId, NOW.minus(7, ChronoUnit.DAYS).minusMillis(1), true, true, 1, 0);
		product(newer, categoryId, NOW.minus(1, ChronoUnit.HOURS), true, true, 1, 0);
		product(tiedSecond, categoryId, NOW.minus(1, ChronoUnit.DAYS), true, true, 1, 0);
		product(tiedFirst, categoryId, NOW.minus(1, ChronoUnit.DAYS), true, true, 1, 0);

		NewArrivalsView result = storefront.getNewArrivals(8, NOW);

		assertEquals(NewArrivalsSelectionWindow.LAST_7_DAYS, result.selectionWindow());
		assertEquals(List.of(newer, tiedFirst, tiedSecond, olderBoundary),
				result.products().stream().map(StorefrontProductView::id).toList());
	}

	@Test
	void selectsThirtyDayWindowWhenTheSevenDayWindowIsEmpty() {
		UUID productId = sellableProductCreated(20);

		NewArrivalsView result = storefront.getNewArrivals(8, NOW);

		assertEquals(NewArrivalsSelectionWindow.LAST_30_DAYS, result.selectionWindow());
		assertEquals(List.of(productId), result.products().stream().map(StorefrontProductView::id).toList());
	}

	@Test
	void selectsNinetyDayWindowWhenEarlierWindowsAreEmpty() {
		UUID productId = sellableProductCreated(60);

		NewArrivalsView result = storefront.getNewArrivals(8, NOW);

		assertEquals(NewArrivalsSelectionWindow.LAST_90_DAYS, result.selectionWindow());
		assertEquals(List.of(productId), result.products().stream().map(StorefrontProductView::id).toList());
	}

	@Test
	void selectsLatestWhenEveryDatedWindowIsEmptyAndHandlesAnEmptyCatalog() {
		UUID categoryId = category(true, null);
		UUID productId = id(40);
		product(productId, categoryId, NOW.minus(100, ChronoUnit.DAYS), true, true, 1, 0);

		NewArrivalsView latest = storefront.getNewArrivals(8, NOW);
		jdbc.update("delete from catalog.stock");
		NewArrivalsView empty = storefront.getNewArrivals(8, NOW);

		assertEquals(NewArrivalsSelectionWindow.LATEST, latest.selectionWindow());
		assertEquals(List.of(productId), latest.products().stream().map(StorefrontProductView::id).toList());
		assertEquals(NewArrivalsSelectionWindow.LATEST, empty.selectionWindow());
		assertTrue(empty.products().isEmpty());
	}

	@Test
	void filtersInactiveHierarchyProductVariantAndUnavailableStockUsingDerivedAvailability() {
		UUID publicCategory = category(true, null);
		UUID inactiveCategory = category(false, null);
		UUID inactiveParent = category(false, null);
		UUID childOfInactive = category(true, inactiveParent);
		product(id(50), publicCategory, NOW.minus(1, ChronoUnit.DAYS), false, true, 5, 0);
		product(id(51), inactiveCategory, NOW.minus(1, ChronoUnit.DAYS), true, true, 5, 0);
		product(id(52), childOfInactive, NOW.minus(1, ChronoUnit.DAYS), true, true, 5, 0);
		product(id(53), publicCategory, NOW.minus(1, ChronoUnit.DAYS), true, false, 5, 0);
		product(id(54), publicCategory, NOW.minus(1, ChronoUnit.DAYS), true, true, 0, 0);
		product(id(55), publicCategory, NOW.minus(1, ChronoUnit.DAYS), true, true, 5, 5);
		UUID available = id(56);
		product(available, publicCategory, NOW.minus(1, ChronoUnit.DAYS), true, true, 5, 4);

		NewArrivalsView result = storefront.getNewArrivals(24, NOW);

		assertEquals(List.of(available), result.products().stream().map(StorefrontProductView::id).toList());
	}

	@Test
	void returnsEachProductOnceWithItsPublicVariantsImagesAndTagsWithoutNPlusOne() {
		UUID categoryId = category(true, null);
		UUID productId = id(60);
		UUID firstVariant = product(productId, categoryId, NOW.minus(1, ChronoUnit.DAYS),
				true, true, 5, 1);
		variant(productId, true, 0, 0);
		jdbc.update("insert into catalog.product_image (id,product_id,url,position,is_primary) values "
				+ "(?,?,?,0,true),(?,?,?,1,false)", id(61), productId, "https://cdn.example/one.jpg",
				id(62), productId, "https://cdn.example/two.jpg");
		jdbc.update("insert into catalog.product_tag (product_id,tag) values (?,?),(?,?)",
				productId, "fitness", productId, "summer");
		SessionFactory sessionFactory = entityManagerFactory.unwrap(SessionFactory.class);
		sessionFactory.getStatistics().clear();

		NewArrivalsView result = storefront.getNewArrivals(8, NOW);

		assertEquals(1, result.products().size());
		assertEquals(2, result.products().getFirst().variants().size());
		assertTrue(result.products().getFirst().variants().stream().anyMatch(value -> value.id().equals(firstVariant)));
		assertEquals(2, result.products().getFirst().images().size());
		assertEquals(List.of("fitness", "summer"), result.products().getFirst().tags());
		assertEquals(1, sessionFactory.getStatistics().getPrepareStatementCount());
	}

	@Test
	void resolvesRequestedPublicProductsAndCategoriesInBatchWhileFilteringInactiveReferences() {
		UUID publicCategory = category(true, null);
		UUID inactiveCategory = category(false, null);
		jdbc.update("update catalog.category set image_url = ?, image_alt = ? where id = ?",
				"https://cdn.example/category.jpg", "Coleção fitness", publicCategory);
		UUID publicProduct = id(70);
		UUID inactiveProduct = id(71);
		product(publicProduct, publicCategory, NOW.minus(1, ChronoUnit.DAYS), true, true, 2, 0);
		product(inactiveProduct, publicCategory, NOW.minus(1, ChronoUnit.DAYS), false, true, 2, 0);
		SessionFactory sessionFactory = entityManagerFactory.unwrap(SessionFactory.class);
		sessionFactory.getStatistics().clear();

		List<StorefrontProductView> products = storefront.getPublicProductsByIds(
				List.of(publicProduct, inactiveProduct), NOW);
		List<StorefrontCategoryView> categories = storefront.getPublicCategoriesByIds(
				List.of(publicCategory, inactiveCategory));
		List<StorefrontCategoryView> allCategories = storefront.getPublicCategories();

		assertEquals(List.of(publicProduct), products.stream().map(StorefrontProductView::id).toList());
		assertEquals(List.of(publicCategory), categories.stream().map(StorefrontCategoryView::id).toList());
		assertEquals("/categories/" + publicCategory, categories.getFirst().publicPath());
		assertEquals("https://cdn.example/category.jpg", categories.getFirst().imageUrl());
		assertEquals("Coleção fitness", categories.getFirst().imageAlt());
		assertTrue(allCategories.stream().anyMatch(category -> category.id().equals(publicCategory)));
		assertTrue(allCategories.stream().noneMatch(category -> category.id().equals(inactiveCategory)));
		assertEquals(3, sessionFactory.getStatistics().getPrepareStatementCount());
	}

	@Test
	void migrationUsesUtcTimestampAndAddsANonRedundantActiveCreationIndex() {
		String dataType = jdbc.queryForObject("select data_type from information_schema.columns "
				+ "where table_schema='catalog' and table_name='product' and column_name='created_at'", String.class);
		String indexDefinition = jdbc.queryForObject("select indexdef from pg_indexes where schemaname='catalog' "
				+ "and indexname='ix_catalog_product_active_created_at'", String.class);
		int derivedColumnCount = jdbc.queryForObject("select count(*) from information_schema.columns "
				+ "where table_schema='catalog' and table_name='stock' and column_name='available_quantity'", Integer.class);

		assertEquals("timestamp with time zone", dataType);
		assertTrue(indexDefinition.toLowerCase().contains("created_at desc"));
		assertTrue(indexDefinition.toLowerCase().contains("where"));
		assertTrue(indexDefinition.toLowerCase().contains("active"));
		assertEquals(0, derivedColumnCount);
	}

	private UUID sellableProductCreated(long daysAgo) {
		UUID productId = UUID.randomUUID();
		product(productId, category(true, null), NOW.minus(daysAgo, ChronoUnit.DAYS), true, true, 1, 0);
		return productId;
	}

	private UUID category(boolean active, UUID parentId) {
		UUID categoryId = UUID.randomUUID();
		String name = "Category " + categoryId;
		jdbc.update("insert into catalog.category (id,name,normalized_name,parent_id,active,created_at,updated_at) "
				+ "values (?,?,?,?,?,?,?)", categoryId, name, name.toLowerCase(java.util.Locale.ROOT),
				parentId, active, utc(NOW), utc(NOW));
		return categoryId;
	}

	private UUID product(UUID productId, UUID categoryId, Instant createdAt, boolean active,
			boolean variantActive, long quantity, long reservedQuantity) {
		jdbc.update("insert into catalog.product (id,category_id,name,price,promotional_price,active,featured,"
				+ "created_at,updated_at,version) values (?,?,?,100.00,80.00,?,false,?,?,0)",
				productId, categoryId, "Product " + productId, active, utc(createdAt), utc(createdAt));
		return variant(productId, variantActive, quantity, reservedQuantity);
	}

	private UUID variant(UUID productId, boolean active, long quantity, long reservedQuantity) {
		UUID variantId = UUID.randomUUID();
		String sku = "SKU-" + variantId.toString().substring(0, 8).toUpperCase(java.util.Locale.ROOT);
		jdbc.update("insert into catalog.product_variant (id,product_id,sku,color,size,cost,active,version) "
				+ "values (?,?,?,'BLACK','M',30.00,?,0)", variantId, productId, sku, active);
		jdbc.update("insert into catalog.stock (id,product_variant_id,quantity,reserved_quantity,minimum_stock,"
				+ "updated_at,version) values (?,?,?,?,0,?,0)", UUID.randomUUID(), variantId, quantity,
				reservedQuantity, utc(NOW));
		return variantId;
	}

	private static UUID id(long value) {
		return new UUID(0, value);
	}

	private static OffsetDateTime utc(Instant value) {
		return value.atOffset(ZoneOffset.UTC);
	}
}
