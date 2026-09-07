package com.spacefit.catalog.application;

import com.spacefit.catalog.application.model.StockItemInput;
import com.spacefit.catalog.application.port.CatalogIdGenerator;
import com.spacefit.catalog.application.port.LabelRepository;
import com.spacefit.catalog.application.port.LabelSequence;
import com.spacefit.catalog.application.port.ProductRepository;
import com.spacefit.catalog.application.port.StockRepository;
import com.spacefit.catalog.domain.category.Category;
import com.spacefit.catalog.domain.label.Label;
import com.spacefit.catalog.domain.label.LabelCode;
import com.spacefit.catalog.domain.product.Product;
import com.spacefit.catalog.domain.product.ProductImage;
import com.spacefit.catalog.domain.product.ProductVariant;
import com.spacefit.catalog.domain.stock.Stock;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CatalogQueryAndLabelServiceTest {

	private static final Instant NOW = Instant.parse("2026-09-03T10:00:00Z");

	@Test
	void quotesOfficialPriceCostAvailabilityAndAggregatesDuplicateItems() {
		ProductRepository products = mock(ProductRepository.class);
		StockRepository stocks = mock(StockRepository.class);
		LabelRepository labels = mock(LabelRepository.class);
		Product product = product();
		ProductVariant variant = product.variants().getFirst();
		Stock stock = Stock.create(UUID.randomUUID(), variant.id(), NOW);
		stock.entry(UUID.randomUUID(), 5, null, NOW.plusSeconds(1));
		when(products.findByVariantIds(any())).thenReturn(List.of(product));
		when(stocks.findByVariantIds(any())).thenReturn(List.of(stock));

		var quote = new CatalogQueryService(products, stocks, labels).quoteVariants(List.of(
				new StockItemInput(variant.id(), 2), new StockItemInput(variant.id(), 1))).getFirst();

		assertEquals(3, quote.requestedQuantity());
		assertEquals(new BigDecimal("80.00"), quote.unitPrice());
		assertEquals(new BigDecimal("40.00"), quote.unitCost());
		assertEquals("https://cdn.spacefit.test/camiseta.jpg", quote.imageUrl());
		assertTrue(quote.sellable());
	}

	@Test
	void quoteMarksRequestUnsellableWhenQuantityExceedsAvailability() {
		ProductRepository products = mock(ProductRepository.class);
		StockRepository stocks = mock(StockRepository.class);
		Product product = product();
		ProductVariant variant = product.variants().getFirst();
		Stock stock = Stock.create(UUID.randomUUID(), variant.id(), NOW);
		stock.entry(UUID.randomUUID(), 1, null, NOW.plusSeconds(1));
		when(products.findByVariantIds(any())).thenReturn(List.of(product));
		when(stocks.findByVariantIds(any())).thenReturn(List.of(stock));

		var quote = new CatalogQueryService(products, stocks, mock(LabelRepository.class))
				.quoteVariants(List.of(new StockItemInput(variant.id(), 2))).getFirst();

		assertFalse(quote.sellable());
	}

	@Test
	void generatesLabelOnceAndReactivatesExistingLabel() {
		ProductRepository products = mock(ProductRepository.class);
		LabelRepository labels = mock(LabelRepository.class);
		LabelSequence sequence = mock(LabelSequence.class);
		CatalogIdGenerator ids = mock(CatalogIdGenerator.class);
		Product product = product();
		UUID variantId = product.variants().getFirst().id();
		when(products.findByVariantIdForUpdate(variantId)).thenReturn(Optional.of(product));
		when(labels.findByProductVariantId(variantId)).thenReturn(Optional.empty());
		when(sequence.nextValue()).thenReturn(42L);
		when(ids.generate()).thenReturn(UUID.randomUUID());
		when(labels.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
		LabelApplicationService service = labelService(labels, products, sequence, ids);

		var created = service.generate(variantId);
		assertEquals("SF-00000042", created.code());

		Label existing = Label.create(created.id(), variantId, new LabelCode(created.code()), NOW);
		existing.deactivate();
		when(labels.findByProductVariantId(variantId)).thenReturn(Optional.of(existing));
		var reactivated = service.generate(variantId);
		assertEquals(created.id(), reactivated.id());
		assertTrue(reactivated.active());
		verify(sequence).nextValue();
	}

	@Test
	void returnsLabelPrintDataWithoutGeneratingDocument() {
		ProductRepository products = mock(ProductRepository.class);
		LabelRepository labels = mock(LabelRepository.class);
		Product product = product();
		ProductVariant variant = product.variants().getFirst();
		Label label = Label.create(UUID.randomUUID(), variant.id(), LabelCode.fromSequence(7), NOW);
		when(labels.findById(label.id())).thenReturn(Optional.of(label));
		when(products.findByVariantId(variant.id())).thenReturn(Optional.of(product));

		var data = labelService(labels, products, mock(LabelSequence.class),
				mock(CatalogIdGenerator.class)).printData(label.id());

		assertEquals(product.name(), data.productName());
		assertEquals(variant.sku(), data.sku());
		assertEquals("SF-00000007", data.barcode());
	}

	private static LabelApplicationService labelService(LabelRepository labels,
			ProductRepository products, LabelSequence sequence, CatalogIdGenerator ids) {
		return new LabelApplicationService(labels, products, sequence, ids,
				Clock.fixed(NOW.plusSeconds(1), ZoneOffset.UTC));
	}

	private static Product product() {
		UUID productId = UUID.randomUUID();
		Category category = Category.create(UUID.randomUUID(), "Roupas", null, null, List.of(), NOW);
		ProductVariant variant = ProductVariant.create(UUID.randomUUID(), productId, "CAM-P-M",
				"Preto", "M", null, new BigDecimal("40"), null);
		Product product = Product.create(productId, category, "Camiseta", null, null,
				new BigDecimal("100"), new BigDecimal("80"), List.of(variant), NOW);
		product.addImage(ProductImage.create(UUID.randomUUID(), productId,
				"https://cdn.spacefit.test/camiseta.jpg", 0), NOW.plusSeconds(1));
		return product;
	}
}
