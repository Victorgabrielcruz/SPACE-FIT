package com.spacefit.catalog.infrastructure.persistence;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers(disabledWithoutDocker = true)
@DataJpaTest(properties = {
		"spring.flyway.locations=classpath:db/migration/identity,classpath:db/migration/customer,classpath:db/migration/catalog,classpath:db/migration/cart,classpath:db/migration/messaging,classpath:db/migration/storefront-content,classpath:db/migration/payment",
		"spring.flyway.clean-disabled=true",
		"spring.jpa.hibernate.ddl-auto=validate"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class CatalogDatabaseMigrationTest {

	@Container
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
			.withDatabaseName("spacefit_catalog_test")
			.withUsername("spacefit")
			.withPassword("spacefit_test");

	@DynamicPropertySource
	static void databaseProperties(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
		registry.add("spring.datasource.username", POSTGRES::getUsername);
		registry.add("spring.datasource.password", POSTGRES::getPassword);
	}

	@Autowired
	JdbcTemplate jdbc;

	@Test
	void appliesCatalogMigrationsAndValidatesJpaMappings() {
		Integer migrations = jdbc.queryForObject("""
				select count(*) from public.flyway_schema_history
				where success = true and description like 'catalog %'
				""", Integer.class);
		List<String> tables = jdbc.queryForList("""
				select table_name from information_schema.tables
				where table_schema = 'catalog'
				""", String.class);

        assertEquals(11, migrations);
        assertEquals(2, jdbc.queryForObject("""
                select count(*) from information_schema.columns where table_schema='catalog'
                and table_name='stock_movement' and column_name in ('original_movement_id','causal_effect')
                """, Integer.class));
		assertEquals(Set.of("category", "product", "product_variant", "product_image",
				"product_tag", "stock", "stock_reservation", "stock_reservation_item", "stock_movement", "label"),
				Set.copyOf(tables));
	}

	@Test
	void enforcesSiblingNamesAndRejectsDirectAndIndirectCategoryCycles() {
		UUID rootId = insertCategory("Roupas", "roupas", null);
		UUID childId = insertCategory("Camisetas", "camisetas", rootId);

		assertThrows(DataAccessException.class,
				() -> insertCategory("Outra camiseta", "camisetas", rootId));
		assertThrows(DataAccessException.class,
				() -> jdbc.update("update catalog.category set parent_id = id where id = ?", rootId));
		assertThrows(DataAccessException.class,
				() -> jdbc.update("update catalog.category set parent_id = ? where id = ?", childId, rootId));
	}

	@Test
	void enforcesProductVariantAndImageRules() {
		UUID categoryId = insertCategory("Acessorios", "acessorios", null);
		UUID productId = insertProduct(categoryId, "Garrafa", "49.90", "39.90");
		insertVariant(productId, "GARRAFA-750", "789100000001", "20.00");

		assertThrows(DataAccessException.class,
				() -> insertVariant(productId, "GARRAFA-750", "789100000002", "20.00"));
		assertThrows(DataAccessException.class,
				() -> insertProduct(categoryId, "Preco invalido", "10.00", "11.00"));

		insertImage(productId, 0, true);
		assertThrows(DataAccessException.class, () -> insertImage(productId, 0, false));
		assertThrows(DataAccessException.class, () -> insertImage(productId, 1, true));
	}

	@Test
	void marksTheFirstExistingVariantAsPrimary() {
		UUID productId = insertProduct(insertCategory("Variantes", "variantes", null), "Produto", "10.00", null);
		UUID first = insertVariant(productId, "VARIANTE-01", null, "5.00");
		UUID second = insertVariant(productId, "VARIANTE-02", null, "5.00");

		jdbc.update("update catalog.product_variant set is_primary = true where id = ?", first);
		assertThrows(DataAccessException.class,
				() -> jdbc.update("update catalog.product_variant set is_primary = true where id = ?", second));
	}

	@Test
	void enforcesStockAndReservationInvariants() {
		UUID variantId = catalogVariant("ESTOQUE-01");
		UUID stockId = UUID.randomUUID();
		jdbc.update("""
				insert into catalog.stock
				(id, product_variant_id, quantity, reserved_quantity, minimum_stock, updated_at, version)
				values (?, ?, 10, 3, 2, current_timestamp, 0)
				""", stockId, variantId);

		assertThrows(DataAccessException.class, () -> jdbc.update("""
				insert into catalog.stock
				(id, product_variant_id, quantity, reserved_quantity, minimum_stock, updated_at, version)
				values (?, ?, 2, 3, 0, current_timestamp, 0)
				""", UUID.randomUUID(), variantId));

		UUID reservationId = UUID.randomUUID();
		UUID referenceId = UUID.randomUUID();
		insertReservation(reservationId, referenceId);
		jdbc.update("""
				insert into catalog.stock_reservation_item
				(id, reservation_id, product_variant_id, quantity) values (?, ?, ?, 2)
				""", UUID.randomUUID(), reservationId, variantId);

		assertThrows(DataAccessException.class,
				() -> insertReservation(UUID.randomUUID(), referenceId));
		assertThrows(DataAccessException.class, () -> jdbc.update("""
				update catalog.stock_reservation
				set status = 'CONSUMED' where id = ?
				""", reservationId));
	}

	@Test
	void validatesMovementSemanticsAndMakesHistoryAppendOnly() {
		UUID variantId = catalogVariant("MOVIMENTO-01");
		UUID movementId = UUID.randomUUID();
		jdbc.update("""
				insert into catalog.stock_movement
				(id, product_variant_id, type, quantity, previous_quantity, new_quantity,
				 previous_reserved_quantity, new_reserved_quantity, created_at)
				values (?, ?, 'ENTRY', 5, 0, 5, 0, 0, current_timestamp)
				""", movementId, variantId);

		assertThrows(DataAccessException.class, () -> jdbc.update("""
				insert into catalog.stock_movement
				(id, product_variant_id, type, quantity, previous_quantity, new_quantity,
				 previous_reserved_quantity, new_reserved_quantity, created_at)
				values (?, ?, 'ENTRY', 5, 0, 4, 0, 0, current_timestamp)
				""", UUID.randomUUID(), variantId));
		assertThrows(DataAccessException.class,
				() -> jdbc.update("delete from catalog.stock_movement where id = ?", movementId));
		assertThrows(DataAccessException.class,
				() -> jdbc.update("update catalog.stock_movement set quantity = 6 where id = ?", movementId));
	}

	@Test
	void deletingAProductCascadesToAllVariantOperationalData() {
		UUID categoryId = insertCategory("Cascata", "cascata", null);
		UUID productId = insertProduct(categoryId, "Produto em cascata", "10.00", null);
		UUID variantId = insertVariant(productId, "CASCATA-01", null, "5.00");
		jdbc.update("""
				insert into catalog.stock (id, product_variant_id, quantity, reserved_quantity, minimum_stock, updated_at, version)
				values (?, ?, 1, 0, 0, current_timestamp, 0)
				""", UUID.randomUUID(), variantId);
		jdbc.update("""
				insert into catalog.stock_movement
				(id, product_variant_id, type, quantity, previous_quantity, new_quantity,
				 previous_reserved_quantity, new_reserved_quantity, created_at)
				values (?, ?, 'ENTRY', 1, 0, 1, 0, 0, current_timestamp)
				""", UUID.randomUUID(), variantId);
		UUID reservationId = UUID.randomUUID();
		insertReservation(reservationId, UUID.randomUUID());
		jdbc.update("""
				insert into catalog.stock_reservation_item (id, reservation_id, product_variant_id, quantity)
				values (?, ?, ?, 1)
				""", UUID.randomUUID(), reservationId, variantId);
		jdbc.update("""
				insert into catalog.label (id, product_variant_id, code, barcode, active, created_at)
				values (?, ?, 'SF-00000002', 'SF-00000002', true, current_timestamp)
				""", UUID.randomUUID(), variantId);

		jdbc.update("delete from catalog.product where id = ?", productId);

		assertEquals(0, jdbc.queryForObject("select count(*) from catalog.product_variant where id = ?", Integer.class, variantId));
		assertEquals(0, jdbc.queryForObject("select count(*) from catalog.stock where product_variant_id = ?", Integer.class, variantId));
		assertEquals(0, jdbc.queryForObject("select count(*) from catalog.stock_movement where product_variant_id = ?", Integer.class, variantId));
		assertEquals(0, jdbc.queryForObject("select count(*) from catalog.stock_reservation_item where product_variant_id = ?", Integer.class, variantId));
		assertEquals(0, jdbc.queryForObject("select count(*) from catalog.stock_reservation where id = ?", Integer.class, reservationId));
		assertEquals(0, jdbc.queryForObject("select count(*) from catalog.label where product_variant_id = ?", Integer.class, variantId));
	}

	@Test
	void createsBoundedLabelSequenceNamedConstraintsAndOperationalIndexes() {
		UUID variantId = catalogVariant("ETIQUETA-01");
		long firstCode = jdbc.queryForObject("select nextval('catalog.label_code_seq')", Long.class);
		jdbc.update("""
				insert into catalog.label
				(id, product_variant_id, code, barcode, active, created_at)
				values (?, ?, 'SF-00000001', 'SF-00000001', true, current_timestamp)
				""", UUID.randomUUID(), variantId);

		assertEquals(1L, firstCode);
		assertThrows(DataAccessException.class, () -> jdbc.update("""
				insert into catalog.label
				(id, product_variant_id, code, barcode, active, created_at)
				values (?, ?, 'INVALID', 'OTHER', true, current_timestamp)
				""", UUID.randomUUID(), variantId));

		List<String> constraints = jdbc.queryForList("""
				select constraint_name from information_schema.table_constraints
				where constraint_schema = 'catalog'
				""", String.class);
		List<String> indexes = jdbc.queryForList("""
				select indexname from pg_indexes where schemaname = 'catalog'
				""", String.class);

		assertTrue(constraints.containsAll(Set.of("uk_product_variant_sku", "uk_stock_variant",
				"uk_reservation_reference", "uk_label_variant", "uk_label_code", "uk_label_barcode")));
		assertTrue(indexes.containsAll(Set.of("uk_category_root_name", "uk_category_parent_name",
				"ix_catalog_category_parent_position",
				"ix_catalog_product_active_created_at",
				"ix_catalog_product_image_primary", "ix_catalog_stock_movement_variant_date",
				"ix_catalog_stock_movement_reference", "ix_catalog_stock_movement_date")));
		assertEquals(1, jdbc.queryForObject("""
				select count(*) from pg_trigger
				where tgname = 'tr_catalog_product_image_one_primary' and tgdeferrable = true
				""", Integer.class));
	}

	private UUID catalogVariant(String sku) {
		UUID categoryId = insertCategory("Categoria " + sku, ("categoria-" + sku).toLowerCase(), null);
		UUID productId = insertProduct(categoryId, "Produto " + sku, "10.00", null);
		return insertVariant(productId, sku, null, "5.00");
	}

	private UUID insertCategory(String name, String normalizedName, UUID parentId) {
		UUID id = UUID.randomUUID();
		jdbc.update("""
				insert into catalog.category
				(id, name, normalized_name, parent_id, active, created_at, updated_at)
				values (?, ?, ?, ?, true, current_timestamp, current_timestamp)
				""", id, name, normalizedName, parentId);
		return id;
	}

	private UUID insertProduct(UUID categoryId, String name, String price, String promotionalPrice) {
		UUID id = UUID.randomUUID();
		jdbc.update("""
				insert into catalog.product
				(id, category_id, name, price, promotional_price, active, featured,
				 created_at, updated_at, version)
				values (?, ?, ?, ?::numeric, ?::numeric, true, false, current_timestamp, current_timestamp, 0)
				""", id, categoryId, name, price, promotionalPrice);
		return id;
	}

	private UUID insertVariant(UUID productId, String sku, String barcode, String cost) {
		UUID id = UUID.randomUUID();
		jdbc.update("""
				insert into catalog.product_variant
				(id, product_id, sku, color, size, barcode, cost, active, version)
				values (?, ?, ?, 'PRETO', 'M', ?, ?::numeric, true, 0)
				""", id, productId, sku, barcode, cost);
		return id;
	}

	private void insertImage(UUID productId, int position, boolean primary) {
		jdbc.update("""
				insert into catalog.product_image (id, product_id, url, position, is_primary)
				values (?, ?, 'https://cdn.spacefit.test/product.jpg', ?, ?)
				""", UUID.randomUUID(), productId, position, primary);
	}

	private void insertReservation(UUID id, UUID referenceId) {
		jdbc.update("""
				insert into catalog.stock_reservation
				(id, reference_type, reference_id, status, created_at)
				values (?, 'ORDER', ?, 'RESERVED', current_timestamp)
				""", id, referenceId);
	}
}
