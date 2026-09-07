package com.spacefit.catalog.application;

import com.spacefit.catalog.application.model.ProductView;
import com.spacefit.catalog.application.model.ProductSearchCriteria;
import com.spacefit.catalog.application.model.PageRequest;
import com.spacefit.catalog.application.model.QuoteView;
import com.spacefit.catalog.application.model.StockItemInput;
import com.spacefit.catalog.application.model.StockView;
import com.spacefit.catalog.application.model.SalesItemView;
import com.spacefit.catalog.application.model.VariantView;
import com.spacefit.catalog.application.port.LabelRepository;
import com.spacefit.catalog.application.port.ProductRepository;
import com.spacefit.catalog.application.port.StockRepository;
import com.spacefit.catalog.domain.DomainValidationException;
import com.spacefit.catalog.domain.label.Label;
import com.spacefit.catalog.domain.label.LabelCode;
import com.spacefit.catalog.domain.product.Product;
import com.spacefit.catalog.domain.product.ProductVariant;
import com.spacefit.catalog.domain.stock.Stock;
import com.spacefit.catalog.domain.TextValues;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public class CatalogQueryService {

	private final ProductRepository products;
	private final StockRepository stocks;
	private final LabelRepository labels;

	public CatalogQueryService(ProductRepository products, StockRepository stocks, LabelRepository labels) {
		this.products = products;
		this.stocks = stocks;
		this.labels = labels;
	}

	@Transactional(readOnly = true)
	public List<QuoteView> quoteVariants(Collection<StockItemInput> requestedItems) {
		Map<UUID, Long> quantities = normalizeQuantities(requestedItems);
		List<Product> foundProducts = products.findByVariantIds(quantities.keySet());
		Map<UUID, Product> productByVariant = new LinkedHashMap<>();
		Map<UUID, ProductVariant> variants = new LinkedHashMap<>();
		for (Product product : foundProducts) {
			for (ProductVariant variant : product.variants()) {
				if (quantities.containsKey(variant.id())) {
					productByVariant.put(variant.id(), product);
					variants.put(variant.id(), variant);
				}
			}
		}
		Map<UUID, Stock> stockByVariant = new LinkedHashMap<>();
		stocks.findByVariantIds(quantities.keySet())
				.forEach(stock -> stockByVariant.put(stock.productVariantId(), stock));
		return quantities.entrySet().stream().map(entry -> {
			UUID variantId = entry.getKey();
			Product product = productByVariant.get(variantId);
			ProductVariant variant = variants.get(variantId);
			Stock stock = stockByVariant.get(variantId);
			if (product == null || variant == null || stock == null) {
				throw new CatalogResourceNotFoundException("Variant", variantId);
			}
			long requested = entry.getValue();
			boolean sellable = product.sellable(variantId, stock) && stock.availableQuantity() >= requested;
			String imageUrl = product.images().stream().filter(image -> image.primary())
					.map(image -> image.url()).findFirst()
					.orElseGet(() -> product.images().stream().findFirst().map(image -> image.url()).orElse(null));
			return new QuoteView(product.id(), variantId, product.name(), variant.sku(), imageUrl,
					product.effectivePrice(variantId), variant.cost(), requested,
					stock.availableQuantity(), sellable);
		}).toList();
	}

	@Transactional(readOnly = true)
	public VariantView findVariant(String identifier) {
		if (identifier == null || identifier.isBlank()) {
			throw new DomainValidationException("Variant identifier is required");
		}
		String normalized = identifier.strip().toUpperCase(Locale.ROOT);
		var bySku = products.findBySku(normalized);
		if (bySku.isPresent()) {
			return VariantView.from(bySku.get().variants().stream()
					.filter(variant -> variant.sku().equals(normalized)).findFirst().orElseThrow());
		}
		var byBarcode = products.findByBarcode(normalized);
		if (byBarcode.isPresent()) {
			return VariantView.from(byBarcode.get().variants().stream()
					.filter(variant -> normalized.equals(variant.barcode())).findFirst().orElseThrow());
		}
		Label label = findLabel(normalized);
		Product product = products.findByVariantId(label.productVariantId())
				.orElseThrow(() -> new CatalogResourceNotFoundException("Variant", normalized));
		return VariantView.from(product.variant(label.productVariantId()));
	}

	@Transactional(readOnly = true)
	public ProductView getProduct(UUID productId) {
		Objects.requireNonNull(productId, "Product id is required");
		return ProductView.from(products.findById(productId)
				.orElseThrow(() -> new CatalogResourceNotFoundException("Product", productId)));
	}

	@Transactional(readOnly = true)
	public List<StockView> lowStock() {
		return stocks.findLowStock().stream().map(StockView::from).toList();
	}

	@Transactional(readOnly = true)
	public List<SalesItemView> searchForSales(String query, int limit) {
		String normalizedQuery = TextValues.required(query, 180, "Sales catalog query");
		if (limit < 1 || limit > 100) {
			throw new DomainValidationException("Sales catalog search limit must be between 1 and 100");
		}
		Map<UUID, Product> selected = new LinkedHashMap<>();
		try {
			VariantView exact = findVariant(normalizedQuery);
			Product exactProduct = products.findById(exact.productId()).orElseThrow();
			selected.put(exactProduct.id(), exactProduct);
		} catch (CatalogResourceNotFoundException | DomainValidationException ignored) {
			// Continue with the textual product/SKU search.
		}
		products.search(new ProductSearchCriteria(normalizedQuery, null, true, null),
				new PageRequest(0, limit)).content().forEach(product -> selected.putIfAbsent(product.id(), product));
		return salesItems(selected.values(), limit);
	}

	@Transactional(readOnly = true)
	public List<SalesItemView> quoteForSales(Collection<StockItemInput> requestedItems) {
		Map<UUID, Long> quantities = normalizeQuantities(requestedItems);
		List<Product> found = products.findByVariantIds(quantities.keySet());
		List<SalesItemView> items = salesItems(found, Integer.MAX_VALUE);
		Map<UUID, SalesItemView> byVariant = new LinkedHashMap<>();
		items.forEach(item -> byVariant.put(item.productVariantId(), item));
		return quantities.entrySet().stream().map(entry -> {
			UUID variantId = entry.getKey();
			SalesItemView item = byVariant.get(variantId);
			if (item == null) {
				throw new CatalogResourceNotFoundException("Variant", variantId);
			}
			return new SalesItemView(item.productId(), item.productVariantId(), item.productName(),
					item.sku(), item.color(), item.size(), item.unitPrice(), item.unitCost(),
					item.availableQuantity(), item.sellable() && item.availableQuantity() >= entry.getValue());
		}).toList();
	}

	private List<SalesItemView> salesItems(Collection<Product> source, int limit) {
		List<Product> visible = source.stream()
				.filter(Product::active).filter(product -> product.category().publiclyVisible()).toList();
		List<UUID> variantIds = visible.stream().flatMap(product -> product.variants().stream())
				.filter(ProductVariant::active).map(ProductVariant::id).toList();
		Map<UUID, Stock> stockByVariant = new LinkedHashMap<>();
		stocks.findByVariantIds(variantIds).forEach(stock -> stockByVariant.put(stock.productVariantId(), stock));
		return visible.stream().flatMap(product -> product.variants().stream()
				.filter(ProductVariant::active).map(variant -> {
					Stock stock = stockByVariant.get(variant.id());
					long available = stock == null ? 0 : stock.availableQuantity();
					return new SalesItemView(product.id(), variant.id(), product.name(), variant.sku(),
							variant.color(), variant.size(), product.effectivePrice(variant.id()), variant.cost(),
							available, product.sellable(variant.id(), stock));
				})).limit(limit).toList();
	}

	private Label findLabel(String identifier) {
		java.util.Optional<Label> label;
		try {
			label = labels.findByCode(new LabelCode(identifier).value());
		} catch (DomainValidationException invalidCode) {
			label = labels.findByBarcode(Label.normalizeBarcode(identifier));
		}
		return label.orElseThrow(() -> new CatalogResourceNotFoundException("Variant", identifier));
	}

	private static Map<UUID, Long> normalizeQuantities(Collection<StockItemInput> items) {
		if (items == null || items.isEmpty()) {
			throw new DomainValidationException("Quote requires at least one variant");
		}
		Map<UUID, Long> normalized = new LinkedHashMap<>();
		for (StockItemInput item : items) {
			Objects.requireNonNull(item, "Quote items cannot contain null");
			Objects.requireNonNull(item.productVariantId(), "Quote variant id is required");
			if (item.quantity() <= 0) {
				throw new DomainValidationException("Quote quantity must be positive");
			}
			try {
				normalized.merge(item.productVariantId(), item.quantity(), Math::addExact);
			} catch (ArithmeticException exception) {
				throw new DomainValidationException("Quote quantity exceeds the supported range");
			}
		}
		return normalized;
	}
}
