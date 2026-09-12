package com.spacefit.catalog.domain.product;

import com.spacefit.catalog.domain.DomainValidationException;
import com.spacefit.catalog.domain.category.Category;
import com.spacefit.catalog.domain.stock.Stock;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductTest {

	private static final Instant NOW = Instant.parse("2026-09-03T00:00:00Z");

	@Test
	void requiresVariantAndValidPrices() {
		UUID productId = UUID.randomUUID();
		assertThrows(ProductVariantConflictException.class,
				() -> Product.create(productId, category(), "Camiseta", null, null,
						new BigDecimal("100.00"), null, List.of(), NOW));
		assertThrows(DomainValidationException.class,
				() -> Product.create(productId, category(), "Camiseta", null, null,
						new BigDecimal("100.001"), null, List.of(variant(productId, "SKU-1", null)), NOW));
		assertThrows(DomainValidationException.class,
				() -> Product.create(productId, category(), "Camiseta", null, null,
						new BigDecimal("100.00"), new BigDecimal("101.00"),
						List.of(variant(productId, "SKU-1", null)), NOW));
	}

	@Test
	void effectivePriceUsesVariantThenPromotionThenRegularPrice() {
		UUID productId = UUID.randomUUID();
		ProductVariant defaultPrice = variant(productId, "SKU-1", null);
		ProductVariant override = variant(productId, "SKU-2", new BigDecimal("70.00"));
		Product product = Product.create(productId, category(), "Camiseta", null, "Space Fit",
				new BigDecimal("100"), new BigDecimal("80"), List.of(defaultPrice, override), NOW);

		assertEquals(new BigDecimal("80.00"), product.effectivePrice(defaultPrice.id()));
		assertEquals(new BigDecimal("70.00"), product.effectivePrice(override.id()));
	}

	@Test
	void normalizesSkuAndProtectsVariantUniquenessAndLastActiveVariant() {
		UUID productId = UUID.randomUUID();
		ProductVariant first = variant(productId, " sku-1 ", null);
		Product product = product(productId, List.of(first));
		assertEquals("SKU-1", first.sku());

		assertThrows(ProductVariantConflictException.class,
				() -> product.addVariant(variant(productId, "SKU-1", null), NOW.plusSeconds(1)));
		assertThrows(ProductVariantConflictException.class,
				() -> product.deactivateVariant(first.id(), NOW.plusSeconds(1)));

		ProductVariant second = variant(productId, "SKU-2", null);
		product.addVariant(second, NOW.plusSeconds(1));
		product.deactivateVariant(first.id(), NOW.plusSeconds(2));
		assertFalse(first.active());
		assertTrue(second.active());
	}

	@Test
	void managesImagePrimaryRemovalAndOrder() {
		UUID productId = UUID.randomUUID();
		Product product = product(productId, List.of(variant(productId, "SKU-1", null)));
		ProductImage first = ProductImage.create(UUID.randomUUID(), productId, "https://img.test/1.jpg", 0);
		ProductImage second = ProductImage.create(UUID.randomUUID(), productId, "https://img.test/2.jpg", 1);

		product.addImage(first, NOW.plusSeconds(1));
		product.addImage(second, NOW.plusSeconds(2));
		assertTrue(first.primary());
		product.setPrimaryImage(second.id(), NOW.plusSeconds(3));
		assertTrue(second.primary());
		assertFalse(first.primary());

		product.reorderImages(List.of(second.id(), first.id()), NOW.plusSeconds(4));
		assertEquals(0, second.position());
		product.removeImage(second.id(), NOW.plusSeconds(5));
		assertTrue(first.primary());
	}

	@Test
	void sellabilityRequiresActiveHierarchyVariantAndAvailableStock() {
		UUID productId = UUID.randomUUID();
		ProductVariant variant = variant(productId, "SKU-1", null);
		Product product = product(productId, List.of(variant));
		Stock stock = Stock.create(UUID.randomUUID(), variant.id(), NOW);
		assertFalse(product.sellable(variant.id(), stock));

		stock.entry(UUID.randomUUID(), 1, UUID.randomUUID(), NOW.plusSeconds(1));
		assertTrue(product.sellable(variant.id(), stock));
		product.deactivate(NOW.plusSeconds(2));
		assertFalse(product.sellable(variant.id(), stock));
	}

	@Test
	void rejectsInvalidImageUrlAndInconsistentRestoredPrimary() {
		UUID productId = UUID.randomUUID();
		assertThrows(DomainValidationException.class,
				() -> ProductImage.create(UUID.randomUUID(), productId, "file:///tmp/image", 0));
		ProductImage image = ProductImage.restore(UUID.randomUUID(), productId,
				"https://img.test/1.jpg", 0, false);
		assertThrows(DomainValidationException.class,
				() -> Product.restore(productId, category(), "P", null, null,
						BigDecimal.ONE, null, true, false, NOW, NOW, 0,
						List.of(variant(productId, "SKU", null)), List.of(image)));
	}

	@Test
	void restoredActiveProductRequiresAnActiveVariant() {
		UUID productId = UUID.randomUUID();
		ProductVariant inactive = ProductVariant.restore(UUID.randomUUID(), productId, "SKU-1",
				"Preto", "M", null, BigDecimal.ZERO, null, true, false, 1);

		assertThrows(ProductVariantConflictException.class,
				() -> Product.restore(productId, category(), "Produto", null, null,
						BigDecimal.ONE, null, true, false, NOW, NOW, 1,
						List.of(inactive), List.of()));
	}

	@Test
	void restoresInactiveProductWithoutVariantsAndRequiresOneBeforeActivation() {
		UUID productId = UUID.randomUUID();
		Product product = Product.restore(productId, category(), "Produto incompleto", null, null,
				BigDecimal.ONE, null, false, false, NOW, NOW, 0, List.of(), List.of());

		assertTrue(product.variants().isEmpty());
		assertThrows(ProductVariantConflictException.class, () -> product.activate(NOW.plusSeconds(1)));

		ProductVariant variant = variant(productId, "SKU-1", null);
		product.addVariant(variant, NOW.plusSeconds(1));
		product.activate(NOW.plusSeconds(2));

		assertTrue(product.active());
		assertTrue(variant.primary());
	}

	@Test
	void inactiveProductCanRemoveItsLastVariant() {
		UUID productId = UUID.randomUUID();
		Product product = product(productId, List.of(variant(productId, "SKU-1", null)));
		product.deactivate(NOW.plusSeconds(1));

		product.removeVariant(product.variants().getFirst().id(), NOW.plusSeconds(2));

		assertTrue(product.variants().isEmpty());
	}

	@Test
	void normalizesTagsAndAllowsRemovingOnlyNonLastVariant() {
		UUID productId = UUID.randomUUID();
		ProductVariant first = variant(productId, "SKU-1", null);
		ProductVariant second = variant(productId, "SKU-2", null);
		Product product = Product.create(productId, category(), "Produto", null, null,
				BigDecimal.TEN, null, List.of(" Fitness ", "FEMININO", "fitness"),
				List.of(first, second), NOW);

		assertEquals(java.util.Set.of("fitness", "feminino"), product.tags());
		assertTrue(first.primary());
		assertEquals(first, product.removeVariant(first.id(), NOW.plusSeconds(1)));
		assertTrue(second.primary());
		assertThrows(ProductVariantConflictException.class,
				() -> product.removeVariant(second.id(), NOW.plusSeconds(2)));
	}

	private static Product product(UUID id, List<ProductVariant> variants) {
		return Product.create(id, category(), "Camiseta", null, null,
				new BigDecimal("100.00"), new BigDecimal("80.00"), variants, NOW);
	}

	private static ProductVariant variant(UUID productId, String sku, BigDecimal price) {
		return ProductVariant.create(UUID.randomUUID(), productId, sku, "Preto", "M", null,
				new BigDecimal("40.00"), price);
	}

	private static Category category() {
		return Category.create(UUID.randomUUID(), "Camisetas", null, null, List.of(), NOW);
	}
}
