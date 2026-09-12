package com.spacefit.catalog.infrastructure.persistence;

import com.spacefit.catalog.domain.category.Category;
import com.spacefit.catalog.domain.label.Label;
import com.spacefit.catalog.domain.label.LabelCode;
import com.spacefit.catalog.domain.product.Product;
import com.spacefit.catalog.domain.product.ProductImage;
import com.spacefit.catalog.domain.product.ProductVariant;
import com.spacefit.catalog.domain.stock.Stock;
import com.spacefit.catalog.domain.stock.StockReference;
import com.spacefit.catalog.domain.stock.StockReservation;
import com.spacefit.catalog.domain.stock.StockReservationItem;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CatalogPersistenceMapperTest {
	private static final Instant NOW = Instant.parse("2026-09-03T12:00:00Z");

	@Test
	void mapsCompleteProductAggregateIncludingHierarchyVariantsAndImages() {
		Category root = Category.create(UUID.randomUUID(), "Roupas", null, null, List.of(), NOW);
		Category child = Category.create(UUID.randomUUID(), "Camisetas", null, root, List.of(), NOW);
		ProductVariant variant = ProductVariant.create(UUID.randomUUID(), UUID.randomUUID(), "CAM-001", "Preto", "M", "7890001", new BigDecimal("20.00"), null);
		Product product = Product.create(variant.productId(), child, "Camiseta", "Dry fit", "Space", new BigDecimal("59.90"), null, List.of(variant), NOW);
		product.addImage(ProductImage.create(UUID.randomUUID(), product.id(), "https://cdn.spacefit.test/camiseta.jpg", 0), NOW.plusSeconds(1));

		CategoryEntity rootEntity = new CategoryEntity(root, null);
		Product mapped = CatalogPersistenceMapper.toDomain(new ProductEntity(product, new CategoryEntity(child, rootEntity)));

		assertEquals(product.id(), mapped.id());
		assertEquals(root.id(), mapped.category().parentId());
		assertEquals("CAM-001", mapped.variants().getFirst().sku());
		assertEquals(1, mapped.images().size());
		assertTrue(mapped.images().getFirst().primary());
	}

	@Test
	void mapsInactiveProductWithoutVariantsOrImages() {
		Category category = Category.create(UUID.randomUUID(), "Roupas", null, null, List.of(), NOW);
		Product product = Product.restore(UUID.randomUUID(), category, "Produto incompleto", null, null,
				new BigDecimal("59.90"), null, false, false, NOW, NOW, 0, List.of(), List.of());

		Product mapped = CatalogPersistenceMapper.toDomain(
				new ProductEntity(product, new CategoryEntity(category, null)));

		assertEquals(product.id(), mapped.id());
		assertTrue(mapped.variants().isEmpty());
		assertTrue(mapped.images().isEmpty());
	}

	@Test
	void mapsInventoryReservationAndLabelStates() {
		UUID variantId = UUID.randomUUID();
		Stock stock = Stock.restore(UUID.randomUUID(), variantId, 12, 2, 3, NOW);
		StockReservation reservation = StockReservation.create(UUID.randomUUID(), new StockReference("ORDER", UUID.randomUUID()), List.of(new StockReservationItem(variantId, 2)), NOW);
		Label label = Label.create(UUID.randomUUID(), variantId, LabelCode.fromSequence(12), NOW);

		assertEquals(10, CatalogPersistenceMapper.toDomain(new StockEntity(stock)).availableQuantity());
		assertEquals(reservation.items(), CatalogPersistenceMapper.toDomain(new StockReservationEntity(reservation)).items());
		assertEquals("SF-00000012", CatalogPersistenceMapper.toDomain(new LabelEntity(label)).code().value());
	}
}
