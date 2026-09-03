package com.spacefit.catalog.application;

import com.spacefit.catalog.application.model.CreateProductCommand;
import com.spacefit.catalog.application.model.VariantInput;
import com.spacefit.catalog.application.port.CatalogIdGenerator;
import com.spacefit.catalog.application.port.CatalogEventPublisher;
import com.spacefit.catalog.application.port.CategoryRepository;
import com.spacefit.catalog.application.port.ProductRepository;
import com.spacefit.catalog.application.port.StockRepository;
import com.spacefit.catalog.domain.category.Category;
import com.spacefit.catalog.domain.product.Product;
import com.spacefit.catalog.domain.stock.Stock;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ProductApplicationServiceTest {

	private static final Instant NOW = Instant.parse("2026-09-03T10:00:00Z");

	@Test
	void createsProductVariantsAndZeroStocksAsOneUseCase() {
		ProductRepository products = mock(ProductRepository.class);
		CategoryRepository categories = mock(CategoryRepository.class);
		StockRepository stocks = mock(StockRepository.class);
		CatalogIdGenerator ids = mock(CatalogIdGenerator.class);
		CatalogEventPublisher events = mock(CatalogEventPublisher.class);
		Category category = category();
		UUID productId = UUID.randomUUID();
		UUID variantA = UUID.randomUUID();
		UUID variantB = UUID.randomUUID();
		when(categories.findById(category.id())).thenReturn(Optional.of(category));
		when(ids.generate()).thenReturn(productId, variantA, variantB, UUID.randomUUID(), UUID.randomUUID());
		when(products.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));
		ProductApplicationService service = new ProductApplicationService(products, categories, stocks,
				ids, events, Clock.fixed(NOW.plusSeconds(1), ZoneOffset.UTC));

		var view = service.create(new CreateProductCommand(category.id(), "Camiseta", null, null,
				new BigDecimal("100"), new BigDecimal("80"), List.of(
				new VariantInput("CAM-P-M", "Preto", "M", null, BigDecimal.TEN, null),
				new VariantInput("CAM-B-G", "Branco", "G", null, BigDecimal.TEN, null))));

		assertEquals(2, view.variants().size());
		ArgumentCaptor<List<Stock>> stockCaptor = ArgumentCaptor.forClass(List.class);
		verify(stocks).saveAll(stockCaptor.capture());
		verify(events).productCreated(any(Product.class));
		assertEquals(2, stockCaptor.getValue().size());
		assertEquals(0, stockCaptor.getValue().getFirst().quantity());
	}

	@Test
	void rejectsGloballyDuplicatedSkuBeforeSaving() {
		ProductRepository products = mock(ProductRepository.class);
		CategoryRepository categories = mock(CategoryRepository.class);
		StockRepository stocks = mock(StockRepository.class);
		CatalogIdGenerator ids = mock(CatalogIdGenerator.class);
		Category category = category();
		when(categories.findById(category.id())).thenReturn(Optional.of(category));
		when(ids.generate()).thenReturn(UUID.randomUUID());
		when(products.existsSku("SKU-1", null)).thenReturn(true);

		assertThrows(DuplicateCatalogValueException.class, () -> service(products, categories, stocks, ids)
				.create(new CreateProductCommand(category.id(), "Produto", null, null,
						BigDecimal.TEN, null, List.of(new VariantInput(
								"sku-1", "Preto", "M", null, BigDecimal.ONE, null)))));
	}

	@Test
	void addingVariantAlsoCreatesItsStock() {
		ProductRepository products = mock(ProductRepository.class);
		CategoryRepository categories = mock(CategoryRepository.class);
		StockRepository stocks = mock(StockRepository.class);
		CatalogIdGenerator ids = mock(CatalogIdGenerator.class);
		UUID productId = UUID.randomUUID();
		Product product = Product.create(productId, category(), "Produto", null, null,
				BigDecimal.TEN, null, List.of(com.spacefit.catalog.domain.product.ProductVariant.create(
						UUID.randomUUID(), productId, "SKU-1", "P", "M", null, BigDecimal.ONE, null)), NOW);
		when(products.findByIdForUpdate(productId)).thenReturn(Optional.of(product));
		when(ids.generate()).thenReturn(UUID.randomUUID(), UUID.randomUUID());
		when(stocks.save(any(Stock.class))).thenAnswer(invocation -> invocation.getArgument(0));

		service(products, categories, stocks, ids).addVariant(productId,
				new VariantInput("SKU-2", "B", "G", null, BigDecimal.ONE, null));

		assertEquals(2, product.variants().size());
		verify(stocks).save(any(Stock.class));
	}

	@Test
	void repeatedProductStatusDoesNotPublishDuplicateEvent() {
		ProductRepository products = mock(ProductRepository.class);
		CategoryRepository categories = mock(CategoryRepository.class);
		StockRepository stocks = mock(StockRepository.class);
		CatalogEventPublisher events = mock(CatalogEventPublisher.class);
		UUID productId = UUID.randomUUID();
		Product product = Product.create(productId, category(), "Produto", null, null,
				BigDecimal.TEN, null, List.of(com.spacefit.catalog.domain.product.ProductVariant.create(
						UUID.randomUUID(), productId, "SKU-STATUS", "P", "M", null,
						BigDecimal.ONE, null)), NOW);
		when(products.findByIdForUpdate(productId)).thenReturn(Optional.of(product));
		when(products.save(product)).thenReturn(product);
		ProductApplicationService service = new ProductApplicationService(products, categories, stocks,
				mock(CatalogIdGenerator.class), events,
				Clock.fixed(NOW.plusSeconds(1), ZoneOffset.UTC));

		service.setActive(productId, true);

		verifyNoInteractions(events);
	}

	private static ProductApplicationService service(ProductRepository products,
			CategoryRepository categories, StockRepository stocks, CatalogIdGenerator ids) {
		return new ProductApplicationService(products, categories, stocks, ids,
				mock(CatalogEventPublisher.class),
				Clock.fixed(NOW.plusSeconds(1), ZoneOffset.UTC));
	}

	private static Category category() {
		return Category.create(UUID.randomUUID(), "Roupas", null, null, List.of(), NOW);
	}
}
