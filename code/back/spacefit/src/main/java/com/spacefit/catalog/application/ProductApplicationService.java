package com.spacefit.catalog.application;

import com.spacefit.catalog.application.model.CreateProductCommand;
import com.spacefit.catalog.application.model.ImageView;
import com.spacefit.catalog.application.model.PageRequest;
import com.spacefit.catalog.application.model.PageResult;
import com.spacefit.catalog.application.model.ProductSearchCriteria;
import com.spacefit.catalog.application.model.ProductView;
import com.spacefit.catalog.application.model.UpdateProductCommand;
import com.spacefit.catalog.application.model.VariantInput;
import com.spacefit.catalog.application.model.VariantView;
import com.spacefit.catalog.application.port.CatalogIdGenerator;
import com.spacefit.catalog.application.port.CatalogEventPublisher;
import com.spacefit.catalog.application.port.CategoryRepository;
import com.spacefit.catalog.application.port.ProductRepository;
import com.spacefit.catalog.application.port.StockRepository;
import com.spacefit.catalog.domain.category.Category;
import com.spacefit.catalog.domain.product.Product;
import com.spacefit.catalog.domain.product.ProductImage;
import com.spacefit.catalog.domain.product.ProductVariant;
import com.spacefit.catalog.domain.stock.Stock;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class ProductApplicationService {

	private final ProductRepository products;
	private final CategoryRepository categories;
	private final StockRepository stocks;
	private final CatalogIdGenerator ids;
	private final CatalogEventPublisher events;
	private final Clock clock;

	public ProductApplicationService(ProductRepository products, CategoryRepository categories,
			StockRepository stocks, CatalogIdGenerator ids, CatalogEventPublisher events, Clock clock) {
		this.products = products;
		this.categories = categories;
		this.stocks = stocks;
		this.ids = ids;
		this.events = events;
		this.clock = clock;
	}

	@Transactional
	public ProductView create(CreateProductCommand command) {
		Objects.requireNonNull(command, "Create product command is required");
		Category category = category(command.categoryId());
		UUID productId = ids.generate();
		List<ProductVariant> variants = createVariants(productId, command.variants());
		Instant now = clock.instant();
		Product product = Product.create(productId, category, command.name(), command.description(),
				command.brand(), command.price(), command.promotionalPrice(), variants, now);
		Product saved = products.save(product);
		stocks.saveAll(variants.stream()
				.map(variant -> Stock.create(ids.generate(), variant.id(), now)).toList());
		events.productCreated(saved);
		return ProductView.from(saved);
	}

	@Transactional
	public ProductView update(UUID productId, UpdateProductCommand command) {
		Objects.requireNonNull(command, "Update product command is required");
		Product product = productForUpdate(productId);
		product.update(category(command.categoryId()), command.name(), command.description(), command.brand(),
				command.price(), command.promotionalPrice(), clock.instant());
		return ProductView.from(products.save(product));
	}

	@Transactional
	public ProductView setActive(UUID productId, boolean active) {
		Product product = productForUpdate(productId);
		boolean previouslyActive = product.active();
		if (active) {
			product.activate(clock.instant());
		} else {
			product.deactivate(clock.instant());
		}
		Product saved = products.save(product);
		if (previouslyActive != saved.active()) {
			if (saved.active()) events.productActivated(saved);
			else events.productDeactivated(saved, null);
		}
		return ProductView.from(saved);
	}

	@Transactional
	public ProductView setFeatured(UUID productId, boolean featured) {
		Product product = productForUpdate(productId);
		product.setFeatured(featured, clock.instant());
		return ProductView.from(products.save(product));
	}

	@Transactional
	public VariantView addVariant(UUID productId, VariantInput input) {
		Objects.requireNonNull(input, "Variant input is required");
		Product product = productForUpdate(productId);
		validateUniqueVariantValues(input, null);
		ProductVariant variant = createVariant(productId, input);
		Instant now = clock.instant();
		product.addVariant(variant, now);
		products.save(product);
		stocks.save(Stock.create(ids.generate(), variant.id(), now));
		return VariantView.from(variant);
	}

	@Transactional
	public VariantView updateVariant(UUID variantId, VariantInput input) {
		Objects.requireNonNull(input, "Variant input is required");
		Product product = productByVariantForUpdate(variantId);
		ProductVariant variant = product.variant(variantId);
		validateUniqueVariantValues(input, variantId);
		variant.update(input.sku(), input.color(), input.size(), input.barcode(), input.cost(), input.price());
		products.save(product);
		return VariantView.from(variant);
	}

	@Transactional
	public VariantView setVariantActive(UUID variantId, boolean active) {
		Product product = productByVariantForUpdate(variantId);
		if (active) {
			product.activateVariant(variantId, clock.instant());
		} else {
			product.deactivateVariant(variantId, clock.instant());
		}
		products.save(product);
		return VariantView.from(product.variant(variantId));
	}

	@Transactional
	public ImageView addImage(UUID productId, String url, int position) {
		Product product = productForUpdate(productId);
		ProductImage image = ProductImage.create(ids.generate(), productId, url, position);
		product.addImage(image, clock.instant());
		products.save(product);
		return ImageView.from(image);
	}

	@Transactional
	public ImageView updateImage(UUID productId, UUID imageId, String url) {
		Product product = productForUpdate(productId);
		product.updateImage(imageId, url, clock.instant());
		products.save(product);
		return ImageView.from(product.image(imageId));
	}

	@Transactional
	public List<ImageView> reorderImages(UUID productId, List<UUID> orderedImageIds) {
		Product product = productForUpdate(productId);
		product.reorderImages(orderedImageIds, clock.instant());
		products.save(product);
		return product.images().stream().map(ImageView::from).toList();
	}

	@Transactional
	public ImageView setPrimaryImage(UUID productId, UUID imageId) {
		Product product = productForUpdate(productId);
		product.setPrimaryImage(imageId, clock.instant());
		products.save(product);
		return ImageView.from(product.image(imageId));
	}

	@Transactional
	public void removeImage(UUID productId, UUID imageId) {
		Product product = productForUpdate(productId);
		product.removeImage(imageId, clock.instant());
		products.save(product);
	}

	@Transactional(readOnly = true)
	public ProductView get(UUID productId) {
		return ProductView.from(product(productId));
	}

	@Transactional(readOnly = true)
	public PageResult<ProductView> search(ProductSearchCriteria criteria, PageRequest pageRequest) {
		PageResult<Product> result = products.search(criteria, pageRequest);
		return new PageResult<>(result.content().stream().map(ProductView::from).toList(),
				result.page(), result.size(), result.totalElements());
	}

	private List<ProductVariant> createVariants(UUID productId, List<VariantInput> inputs) {
		if (inputs == null) {
			return List.of();
		}
		List<ProductVariant> variants = new ArrayList<>();
		for (VariantInput input : inputs) {
			Objects.requireNonNull(input, "Product variants cannot contain null");
			validateUniqueVariantValues(input, null);
			variants.add(createVariant(productId, input));
		}
		return variants;
	}

	private ProductVariant createVariant(UUID productId, VariantInput input) {
		return ProductVariant.create(ids.generate(), productId, input.sku(), input.color(), input.size(),
				input.barcode(), input.cost(), input.price());
	}

	private void validateUniqueVariantValues(VariantInput input, UUID excludedVariantId) {
		String sku = ProductVariant.normalizeSku(input.sku());
		if (products.existsSku(sku, excludedVariantId)) {
			throw new DuplicateCatalogValueException("SKU");
		}
		String barcode = ProductVariant.normalizeBarcode(input.barcode());
		if (barcode != null && products.existsBarcode(barcode, excludedVariantId)) {
			throw new DuplicateCatalogValueException("barcode");
		}
	}

	private Category category(UUID categoryId) {
		Objects.requireNonNull(categoryId, "Category id is required");
		return categories.findById(categoryId)
				.orElseThrow(() -> new CatalogResourceNotFoundException("Category", categoryId));
	}

	private Product product(UUID productId) {
		Objects.requireNonNull(productId, "Product id is required");
		return products.findById(productId)
				.orElseThrow(() -> new CatalogResourceNotFoundException("Product", productId));
	}

	private Product productForUpdate(UUID productId) {
		Objects.requireNonNull(productId, "Product id is required");
		return products.findByIdForUpdate(productId)
				.orElseThrow(() -> new CatalogResourceNotFoundException("Product", productId));
	}

	private Product productByVariantForUpdate(UUID variantId) {
		Objects.requireNonNull(variantId, "Variant id is required");
		return products.findByVariantIdForUpdate(variantId)
				.orElseThrow(() -> new CatalogResourceNotFoundException("Variant", variantId));
	}
}
