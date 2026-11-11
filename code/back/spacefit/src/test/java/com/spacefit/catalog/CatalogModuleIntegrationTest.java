package com.spacefit.catalog;

import com.spacefit.catalog.application.InventoryQueryService;
import com.spacefit.catalog.application.ProductApplicationService;
import com.spacefit.catalog.application.model.InventorySearchCriteria;
import com.spacefit.catalog.application.model.InventorySort;
import com.spacefit.catalog.application.model.InventoryStatus;
import com.spacefit.catalog.application.model.PageRequest;
import com.spacefit.catalog.application.model.ProductSearchCriteria;
import com.spacefit.catalog.domain.stock.InsufficientStockException;
import com.spacefit.messaging.BusinessMessagePublisher;
import com.spacefit.shared.AuditApi;
import com.spacefit.shared.CorrelationContext;
import com.spacefit.shared.CurrentActor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;

@Testcontainers(disabledWithoutDocker = true)
@ApplicationModuleTest
class CatalogModuleIntegrationTest {

	@Container
	@ServiceConnection
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
			.withDatabaseName("spacefit_catalog_module_test")
			.withUsername("spacefit")
			.withPassword("spacefit_test");

	@DynamicPropertySource
	static void databaseProperties(DynamicPropertyRegistry registry) {
		registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
		registry.add("spring.flyway.locations",
				() -> "classpath:db/migration/catalog,classpath:db/migration/order");
	}

	@MockitoBean CancellationStockAuthority cancellationStockAuthority;
	@MockitoBean CurrentActor currentActor;
	@MockitoBean CorrelationContext httpCorrelations;
	@MockitoBean AuditApi audit;
	@MockitoBean BusinessMessagePublisher messages;

	@Autowired CatalogQueryApi queries;
	@Autowired CatalogInventoryApi inventory;
	@Autowired CatalogSalesApi sales;
	@Autowired ProductApplicationService products;
	@Autowired InventoryQueryService inventoryQueries;
	@Autowired JdbcTemplate jdbc;
	@Autowired PlatformTransactionManager transactionManager;

	@Test
	void exposesAllBoundariesAndCompletesAnOrderInventoryLifecycle() {
		Seed seed = seed(5, "ORDER-LIFECYCLE");
		UUID orderId = UUID.randomUUID();
		UUID actorId = UUID.randomUUID();
		UUID correlationId = UUID.randomUUID();

		CatalogQuote quote = queries.quoteVariants(List.of(
				new CatalogItemRequest(seed.variantId(), 2))).getFirst();
		CatalogOrderQuote orderQuote = inventory.quoteForOrder(List.of(
				new CatalogItemRequest(seed.variantId(), 2))).getFirst();
		CatalogReservationResult reserved = inventory.reserve("ORDER", orderId,
				List.of(new CatalogItemRequest(seed.variantId(), 2)), actorId, correlationId);
		CatalogReservationResult consumed = inventory.consumeReservation("ORDER", orderId,
				actorId, correlationId);
		CatalogReservationResult consumedRetry = inventory.consumeReservation("ORDER", orderId,
				actorId, correlationId);
		UUID cancelledOrderId = UUID.randomUUID();
		inventory.reserve("ORDER", cancelledOrderId, List.of(new CatalogItemRequest(seed.variantId(), 1)),
				actorId, correlationId);
		CatalogReservationResult released = inventory.releaseReservation("ORDER", cancelledOrderId,
				actorId, correlationId);
		CatalogReservationResult releasedRetry = inventory.releaseReservation("ORDER", cancelledOrderId,
				actorId, correlationId);

		assertNotNull(queries.getProduct(seed.productId()));
		assertEquals(new BigDecimal("80.00"), quote.unitPrice());
		assertEquals(new BigDecimal("30.00"), orderQuote.unitCost());
		assertEquals("RESERVED", reserved.status());
		assertEquals("CONSUMED", consumed.status());
		assertEquals(consumed.reservationId(), consumedRetry.reservationId());
		assertEquals("RELEASED", released.status());
		assertEquals(released.reservationId(), releasedRetry.reservationId());
		assertEquals(3L, quantity(seed.variantId()));
		assertEquals(0L, reserved(seed.variantId()));
		assertEquals(2, count("select count(*) from catalog.stock_movement where reference_id = ?", orderId));
		assertEquals(2, count("select count(*) from catalog.stock_movement where reference_id = ?", cancelledOrderId));
		verify(messages, atLeastOnce()).publish(any(UUID.class), any(String.class), eq(1),
				any(Instant.class), eq(correlationId), any(UUID.class), any());
	}

	@Test
	void twoCounterSalesCannotConsumeTheLastUnit() throws Exception {
		Seed seed = seed(1, "LAST-UNIT");
		UUID actorId = UUID.randomUUID();
		CountDownLatch ready = new CountDownLatch(2);
		CountDownLatch start = new CountDownLatch(1);
		Callable<Object> first = saleAttempt(seed.variantId(), UUID.randomUUID(), actorId, ready, start);
		Callable<Object> second = saleAttempt(seed.variantId(), UUID.randomUUID(), actorId, ready, start);

		try (var executor = Executors.newFixedThreadPool(2)) {
			var firstResult = executor.submit(first);
			var secondResult = executor.submit(second);
			ready.await();
			start.countDown();
			Object a = firstResult.get();
			Object b = secondResult.get();

			assertEquals(1, List.of(a, b).stream().filter(List.class::isInstance).count());
			assertEquals(1, List.of(a, b).stream().filter(InsufficientStockException.class::isInstance).count());
		}
		assertEquals(0L, quantity(seed.variantId()));
		assertEquals(1, count("select count(*) from catalog.stock_movement where type = 'COUNTER_SALE' "
				+ "and product_variant_id = ?", seed.variantId()));
	}

	@Test
	void salesSearchReturnsCostOnlyThroughTheSalesContract() {
		Seed seed = seed(4, "SEARCHABLE-SKU");

		CatalogSalesItem item = sales.search("Produto SEARCHABLE", 10).getFirst();

		assertEquals(seed.variantId(), item.productVariantId());
		assertEquals(new BigDecimal("30.00"), item.unitCost());
		assertEquals(4, item.availableQuantity());
		assertInstanceOf(CatalogVariantSnapshot.class, queries.findVariant("searchable-sku"));
	}

	@Test
	@WithMockUser(authorities = "CATALOG_READ")
	void productSearchByParentCategoryIncludesEveryDescendantButNotSiblings() {
		UUID root = category("Raiz " + UUID.randomUUID());
		UUID child = category("Filha " + UUID.randomUUID(), root);
		UUID grandchild = category("Neta " + UUID.randomUUID(), child);
		UUID sibling = category("Irma " + UUID.randomUUID());
		product(root, "Produto raiz");
		product(child, "Produto filha");
		product(grandchild, "Produto neta");
		product(sibling, "Produto irma");

		var result = products.search(new ProductSearchCriteria(null, root, null, null),
				new PageRequest(0, 20));

		assertEquals(3, result.totalElements());
		assertEquals(List.of("Produto filha", "Produto neta", "Produto raiz"), result.content().stream()
				.map(product -> product.name()).sorted().toList());
	}

	@Test
	@WithMockUser(authorities = "STOCK_READ")
	void inventorySearchUsesServerPaginationAndIncludesDescendantCategories() {
		String marker = UUID.randomUUID().toString();
		UUID root = category("Estoque raiz " + marker);
		UUID child = category("Estoque filha " + marker, root);
		UUID grandchild = category("Estoque neta " + marker, child);
		UUID sibling = category("Estoque irma " + marker);
		inventoryProduct(root, "Raiz " + marker, 8, 2);
		UUID lowVariant = inventoryProduct(child, "Filha " + marker, 2, 3);
		inventoryProduct(grandchild, "Neta " + marker, 0, 1);
		inventoryProduct(sibling, "Irma " + marker, 9, 1);

		var all = inventoryQueries.search(new InventorySearchCriteria(marker, root,
				InventoryStatus.ALL, InventorySort.QUANTITY_ASC), new PageRequest(0, 2));
		var low = inventoryQueries.search(new InventorySearchCriteria(marker, root,
				InventoryStatus.LOW, InventorySort.NAME_ASC), new PageRequest(0, 20));

		assertEquals(3, all.totalElements());
		assertEquals(2, all.content().size());
		assertEquals(0, all.content().getFirst().availableQuantity());
		assertEquals(List.of(lowVariant), low.content().stream().map(item -> item.variantId()).toList());
		assertEquals(lowVariant, inventoryQueries.get(lowVariant).variantId());
	}

	@Test
	void concurrentCategoryMovesCannotCommitACycle() throws Exception {
		UUID first = category("Primeira " + UUID.randomUUID());
		UUID second = category("Segunda " + UUID.randomUUID());
		CountDownLatch ready = new CountDownLatch(2);
		CountDownLatch start = new CountDownLatch(1);
		Callable<Boolean> firstMove = categoryMove(first, second, ready, start);
		Callable<Boolean> secondMove = categoryMove(second, first, ready, start);

		try (var executor = Executors.newFixedThreadPool(2)) {
			var a = executor.submit(firstMove);
			var b = executor.submit(secondMove);
			ready.await();
			start.countDown();
			assertEquals(1, List.of(a.get(), b.get()).stream().filter(Boolean::booleanValue).count());
		}
		assertEquals(0, count("select count(*) from catalog.category a join catalog.category b "
				+ "on a.parent_id = b.id and b.parent_id = a.id where a.id = ?", first));
	}

	private Callable<Object> saleAttempt(UUID variantId, UUID saleId, UUID actorId,
			CountDownLatch ready, CountDownLatch start) {
		return () -> {
			ready.countDown();
			start.await();
			try {
				return sales.consumeCounterSale(saleId, List.of(new CatalogItemRequest(variantId, 1)),
						actorId, UUID.randomUUID());
			} catch (InsufficientStockException failure) {
				return failure;
			}
		};
	}

	private Callable<Boolean> categoryMove(UUID categoryId, UUID parentId,
			CountDownLatch ready, CountDownLatch start) {
		return () -> {
			ready.countDown();
			start.await();
			try {
				new TransactionTemplate(transactionManager).executeWithoutResult(status -> jdbc.update(
						"update catalog.category set parent_id = ?, updated_at = current_timestamp where id = ?",
						parentId, categoryId));
				return true;
			} catch (DataAccessException failure) {
				return false;
			}
		};
	}

	private Seed seed(long quantity, String sku) {
		UUID categoryId = category("Categoria " + sku);
		UUID productId = UUID.randomUUID();
		UUID variantId = UUID.randomUUID();
		jdbc.update("insert into catalog.product (id,category_id,name,price,promotional_price,active,featured,"
				+ "created_at,updated_at,version) values (?,?,?,100.00,80.00,true,false,current_timestamp,current_timestamp,0)",
				productId, categoryId, "Produto " + sku);
		jdbc.update("insert into catalog.product_variant (id,product_id,sku,color,size,cost,active,version) "
				+ "values (?,?,?,'PRETO','M',30.00,true,0)", variantId, productId, sku);
		jdbc.update("insert into catalog.stock (id,product_variant_id,quantity,reserved_quantity,minimum_stock,"
				+ "updated_at,version) values (?,?,?,0,0,current_timestamp,0)", UUID.randomUUID(), variantId, quantity);
		return new Seed(productId, variantId);
	}

	private UUID category(String name) {
		return category(name, null);
	}

	private UUID category(String name, UUID parentId) {
		UUID id = UUID.randomUUID();
		jdbc.update("insert into catalog.category (id,name,normalized_name,parent_id,active,created_at,updated_at) "
				+ "values (?,?,?,?,true,current_timestamp,current_timestamp)",
				id, name, name.strip().toLowerCase(), parentId);
		return id;
	}

	private UUID product(UUID categoryId, String name) {
		UUID productId = UUID.randomUUID();
		UUID variantId = UUID.randomUUID();
		jdbc.update("insert into catalog.product (id,category_id,name,price,active,featured,created_at,updated_at,version) "
				+ "values (?,?,?,100.00,true,false,current_timestamp,current_timestamp,0)",
				productId, categoryId, name);
		jdbc.update("insert into catalog.product_variant (id,product_id,sku,color,size,cost,active,version) "
				+ "values (?,?,?,'PRETO','M',30.00,true,0)", variantId, productId,
				"SKU-" + variantId.toString().toUpperCase(java.util.Locale.ROOT));
		return productId;
	}

	private UUID inventoryProduct(UUID categoryId, String name, long quantity, long minimumStock) {
		UUID productId = product(categoryId, name);
		UUID variantId = jdbc.queryForObject(
				"select id from catalog.product_variant where product_id = ?", UUID.class, productId);
		jdbc.update("insert into catalog.stock (id,product_variant_id,quantity,reserved_quantity,minimum_stock,"
				+ "updated_at,version) values (?,?,?,0,?,current_timestamp,0)",
				UUID.randomUUID(), variantId, quantity, minimumStock);
		return variantId;
	}

	private long quantity(UUID variantId) {
		return jdbc.queryForObject("select quantity from catalog.stock where product_variant_id = ?",
				Long.class, variantId);
	}

	private long reserved(UUID variantId) {
		return jdbc.queryForObject("select reserved_quantity from catalog.stock where product_variant_id = ?",
				Long.class, variantId);
	}

	private int count(String sql, Object... arguments) {
		return jdbc.queryForObject(sql, Integer.class, arguments);
	}

	private record Seed(UUID productId, UUID variantId) {}
}
