package com.spacefit.cart;

import com.spacefit.cart.application.CartApplicationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = "spring.docker.compose.enabled=false")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class CartCatalogIntegrationTest {

	@Container
	@ServiceConnection
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
			.withDatabaseName("spacefit_cart_catalog_test")
			.withUsername("spacefit")
			.withPassword("spacefit_test");

	@Autowired CartApplicationService carts;
	@Autowired JdbcTemplate jdbc;

	@Test
	void usesCatalogBatchPricesWithoutReservingOrChangingStock() {
		UUID customerId = UUID.randomUUID();
		Seed first = seed("CART-CATALOG-A", "80.00", 5);
		Seed second = seed("CART-CATALOG-B", "25.50", 4);

		carts.addItem(customerId, first.variantId(), 2);
		carts.addItem(customerId, second.variantId(), 3);
		var quoted = carts.getCart(customerId);

		assertEquals(2, quoted.items().size());
		assertEquals(new BigDecimal("236.50"), quoted.subtotal());
		assertEquals(5L, stockQuantity(first.variantId()));
		assertEquals(4L, stockQuantity(second.variantId()));
		assertEquals(0L, reservedQuantity(first.variantId()));
		assertEquals(0L, reservedQuantity(second.variantId()));
		assertEquals(0, count("select count(*) from catalog.stock_reservation"));
		assertEquals(0, count("select count(*) from catalog.stock_movement where product_variant_id in (?, ?)",
				first.variantId(), second.variantId()));
	}

	private Seed seed(String sku, String price, long quantity) {
		UUID categoryId = UUID.randomUUID();
		UUID productId = UUID.randomUUID();
		UUID variantId = UUID.randomUUID();
		jdbc.update("insert into catalog.category (id,name,normalized_name,active,created_at,updated_at) "
				+ "values (?,?,?,true,current_timestamp,current_timestamp)",
				categoryId, "Categoria " + sku, ("categoria " + sku).toLowerCase());
		jdbc.update("insert into catalog.product (id,category_id,name,price,active,featured,created_at,updated_at,version) "
				+ "values (?,?,?,?::numeric,true,false,current_timestamp,current_timestamp,0)",
				productId, categoryId, "Produto " + sku, price);
		jdbc.update("insert into catalog.product_variant (id,product_id,sku,color,size,cost,active,version) "
				+ "values (?,?,?,'PRETO','M',10.00,true,0)", variantId, productId, sku);
		jdbc.update("insert into catalog.stock (id,product_variant_id,quantity,reserved_quantity,minimum_stock,updated_at,version) "
				+ "values (?,?,?,0,0,current_timestamp,0)", UUID.randomUUID(), variantId, quantity);
		return new Seed(variantId);
	}

	private long stockQuantity(UUID variantId) {
		return jdbc.queryForObject("select quantity from catalog.stock where product_variant_id = ?",
				Long.class, variantId);
	}

	private long reservedQuantity(UUID variantId) {
		return jdbc.queryForObject("select reserved_quantity from catalog.stock where product_variant_id = ?",
				Long.class, variantId);
	}

	private int count(String sql, Object... arguments) {
		return jdbc.queryForObject(sql, Integer.class, arguments);
	}

	private record Seed(UUID variantId) {}
}
