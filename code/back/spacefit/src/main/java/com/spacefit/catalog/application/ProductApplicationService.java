package com.spacefit.catalog.application;

import com.spacefit.catalog.application.model.CreateProductCommand;
import com.spacefit.catalog.application.model.CatalogSummaryView;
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
import com.spacefit.catalog.application.port.CatalogSecurityContext;
import com.spacefit.catalog.application.port.StockRepository;
import com.spacefit.catalog.domain.category.Category;
import com.spacefit.catalog.domain.product.Product;
import com.spacefit.catalog.domain.product.ProductImage;
import com.spacefit.catalog.domain.product.ProductVariant;
import com.spacefit.catalog.domain.stock.Stock;
import com.spacefit.catalog.domain.CatalogConflictException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.prepost.PreAuthorize;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.HashSet;
import java.util.Set;

public class ProductApplicationService {

	private final ProductRepository products;
	private final CategoryRepository categories;
	private final StockRepository stocks;
	private final CatalogIdGenerator ids;
	private final CatalogEventPublisher events;
	private final CatalogSecurityContext security;
	private final Clock clock;

	public ProductApplicationService(ProductRepository products, CategoryRepository categories,
			StockRepository stocks, CatalogIdGenerator ids, CatalogEventPublisher events,
			CatalogSecurityContext security, Clock clock) {
		this.products = products;
		this.categories = categories;
		this.stocks = stocks;
		this.ids = ids;
		this.events = events;
		this.security = security;
		this.clock = clock;
	}

	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_PRODUCT_CREATE)
	public ProductView create(CreateProductCommand command) {
		Objects.requireNonNull(command, "Create product command is required");
		Category category = category(command.categoryId());
		UUID productId = ids.generate();
		List<ProductVariant> variants = createVariants(productId, command.variants());
		Instant now = clock.instant();
		Product product = Product.create(productId, category, command.name(), command.description(),
				command.brand(), command.price(), command.promotionalPrice(), command.tags(), variants, now);
		Product saved = products.save(product);
		stocks.saveAll(variants.stream()
				.map(variant -> Stock.create(ids.generate(), variant.id(), now)).toList());
		events.productCreated(saved);
		return ProductView.from(saved);
	}

	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_PRODUCT_UPDATE)
	public ProductView update(UUID productId, UpdateProductCommand command) {
		Objects.requireNonNull(command, "Update product command is required");
		Product product = productForUpdate(productId);
		BigDecimal previousPrice = product.price();
		product.update(category(command.categoryId()), command.name(), command.description(), command.brand(),
				command.price(), command.promotionalPrice(), command.tags(), clock.instant());
		Product saved = products.save(product);
		if (previousPrice.compareTo(saved.price()) != 0) {
			security.audit("PRODUCT_PRICE_CHANGED", "PRODUCT", saved.id(), java.util.Map.of(
					"previousPrice", previousPrice.toPlainString(),
					"newPrice", saved.price().toPlainString(),
					"productId", saved.id().toString()));
		}
		return ProductView.from(saved);
	}

	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_PRODUCT_STATUS_PERMISSION)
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
			else {
				events.productDeactivated(saved, "ADMIN_REQUEST");
				security.audit("PRODUCT_DEACTIVATED", "PRODUCT", saved.id(), java.util.Map.of(
						"reason", "ADMIN_REQUEST", "productId", saved.id().toString()));
			}
		}
		return ProductView.from(saved);
	}

	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_PRODUCT_UPDATE)
	public ProductView setFeatured(UUID productId, boolean featured) {
		Product product = productForUpdate(productId);
		product.setFeatured(featured, clock.instant());
		return ProductView.from(products.save(product));
	}

	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_VARIANT_MANAGE)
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
	@PreAuthorize(CatalogPermissions.HAS_VARIANT_MANAGE)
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
	@PreAuthorize(CatalogPermissions.HAS_VARIANT_MANAGE)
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
	@PreAuthorize(CatalogPermissions.HAS_VARIANT_MANAGE)
	public void removeVariant(UUID variantId) {
		Product product = productByVariantForUpdate(variantId);
		boolean primary = product.variant(variantId).primary();
		if (primary) {
			products.clearPrimaryVariant(variantId);
		}
		product.removeVariant(variantId, clock.instant());
		products.save(product);
		security.audit("PRODUCT_VARIANT_DELETED", "PRODUCT_VARIANT", variantId,
				java.util.Map.of("productId", product.id().toString()));
	}

	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_PRODUCT_DELETE)
	public void delete(UUID productId) {
		Product product = productForUpdate(productId);
		UUID actorId = security.requireActorId();
		products.delete(product);
		events.productDeleted(product, actorId);
		security.audit("PRODUCT_DELETED", "PRODUCT", productId,
				java.util.Map.of("productName", product.name()));
	}

	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_PRODUCT_CREATE)
	public ProductView duplicate(UUID sourceProductId, String requestedName) {
		Product source = product(sourceProductId);
		UUID productId = ids.generate();
		Set<String> reservedSkus = new HashSet<>();
		List<ProductVariant> variants = source.variants().stream().map(variant -> ProductVariant.create(
				ids.generate(), productId, nextCopySku(variant.sku(), reservedSkus), variant.color(), variant.size(),
				null, variant.cost(), variant.price())).toList();
		Instant now = clock.instant();
		String name = requestedName == null || requestedName.isBlank() ? copyName(source.name()) : requestedName;
		Product duplicate = Product.create(productId, source.category(), name, source.description(), source.brand(),
				source.price(), source.promotionalPrice(), source.tags(), variants, now);
		duplicate.deactivate(now);
		Product saved = products.save(duplicate);
		stocks.saveAll(variants.stream().map(variant -> Stock.create(ids.generate(), variant.id(), now)).toList());
		events.productCreated(saved);
		security.audit("PRODUCT_DUPLICATED", "PRODUCT", saved.id(),
				java.util.Map.of("sourceProductId", sourceProductId.toString()));
		return ProductView.from(saved);
	}

	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_IMAGE_MANAGE)
	public ImageView addImage(UUID productId, String url, int position) {
		Product product = productForUpdate(productId);
		ProductImage image = ProductImage.create(ids.generate(), productId, url, position);
		product.addImage(image, clock.instant());
		products.save(product);
		return ImageView.from(image);
	}

	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_IMAGE_MANAGE)
	public ImageView updateImage(UUID productId, UUID imageId, String url) {
		Product product = productForUpdate(productId);
		product.updateImage(imageId, url, clock.instant());
		products.save(product);
		return ImageView.from(product.image(imageId));
	}

	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_IMAGE_MANAGE)
	public List<ImageView> reorderImages(UUID productId, List<UUID> orderedImageIds) {
		Product product = productForUpdate(productId);
		product.reorderImages(orderedImageIds, clock.instant());
		products.save(product);
		return product.images().stream().map(ImageView::from).toList();
	}

	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_IMAGE_MANAGE)
	public ImageView setPrimaryImage(UUID productId, UUID imageId) {
		Product product = productForUpdate(productId);
		product.setPrimaryImage(imageId, clock.instant());
		products.save(product);
		return ImageView.from(product.image(imageId));
	}

	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_IMAGE_MANAGE)
	public void removeImage(UUID productId, UUID imageId) {
		Product product = productForUpdate(productId);
		product.removeImage(imageId, clock.instant());
		products.save(product);
	}

	@Transactional(readOnly = true)
	@PreAuthorize(CatalogPermissions.HAS_CATALOG_READ)
	public ProductView get(UUID productId) {
		return ProductView.from(product(productId));
	}

	@Transactional(readOnly = true)
	@PreAuthorize(CatalogPermissions.HAS_CATALOG_READ)
	public PageResult<ProductView> search(ProductSearchCriteria criteria, PageRequest pageRequest) {
		PageResult<Product> result = products.search(criteria, pageRequest);
		return new PageResult<>(result.content().stream().map(ProductView::from).toList(),
				result.page(), result.size(), result.totalElements());
	}

	@Transactional(readOnly = true)
	@PreAuthorize(CatalogPermissions.HAS_CATALOG_READ)
	public CatalogSummaryView summary() {
		Instant monthStart = YearMonth.now(clock).atDay(1).atStartOfDay(clock.getZone()).toInstant();
		return products.summary(monthStart);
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

	private String nextCopySku(String sourceSku, Set<String> reservedSkus) {
		for (int sequence = 1; sequence <= 999; sequence++) {
			String suffix = sequence == 1 ? "-COPY" : "-COPY-" + sequence;
			String prefix = sourceSku.substring(0, Math.min(sourceSku.length(), 64 - suffix.length()));
			String candidate = prefix + suffix;
			if (!reservedSkus.contains(candidate) && !products.existsSku(candidate, null)) {
				reservedSkus.add(candidate);
				return candidate;
			}
		}
		throw new CatalogConflictException("Unable to generate a unique SKU for the duplicated product");
	}

	private static String copyName(String sourceName) {
		String suffix = " (Cópia)";
		return sourceName.substring(0, Math.min(sourceName.length(), 180 - suffix.length())) + suffix;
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
