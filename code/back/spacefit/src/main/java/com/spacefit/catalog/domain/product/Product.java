package com.spacefit.catalog.domain.product;

import com.spacefit.catalog.domain.DomainValidationException;
import com.spacefit.catalog.domain.MoneyValues;
import com.spacefit.catalog.domain.TextValues;
import com.spacefit.catalog.domain.category.Category;
import com.spacefit.catalog.domain.stock.Stock;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class Product {

	private final UUID id;
	private Category category;
	private String name;
	private String description;
	private String brand;
	private BigDecimal price;
	private BigDecimal promotionalPrice;
	private Set<String> tags;
	private boolean active;
	private boolean featured;
	private final Instant createdAt;
	private Instant updatedAt;
	private long version;
	private final List<ProductVariant> variants;
	private final List<ProductImage> images;

	private Product(UUID id, Category category, String name, String description, String brand,
			BigDecimal price, BigDecimal promotionalPrice, Collection<String> tags, boolean active, boolean featured,
			Instant createdAt, Instant updatedAt, long version, List<ProductVariant> variants,
			List<ProductImage> images) {
		this.id = Objects.requireNonNull(id, "Product id is required");
		this.category = Objects.requireNonNull(category, "Product category is required");
		this.name = TextValues.required(name, 180, "Product name");
		this.description = optionalDescription(description);
		this.brand = TextValues.optional(brand, 120, "Product brand");
		setPrices(price, promotionalPrice);
		this.tags = normalizeTags(tags);
		if (active && !category.publiclyVisible()) {
			throw new DomainValidationException("Active product requires an active category hierarchy");
		}
		this.active = active;
		this.featured = featured;
		this.createdAt = Objects.requireNonNull(createdAt, "Product creation timestamp is required");
		this.updatedAt = Objects.requireNonNull(updatedAt, "Product update timestamp is required");
		if (updatedAt.isBefore(createdAt)) {
			throw new DomainValidationException("Product update timestamp cannot precede creation");
		}
		if (version < 0) {
			throw new DomainValidationException("Product version cannot be negative");
		}
		this.version = version;
		this.variants = validateVariants(variants);
		ensurePrimaryVariant();
		if (active && this.variants.stream().noneMatch(ProductVariant::active)) {
			throw new ProductVariantConflictException("Active product requires at least one active variant");
		}
		this.images = validateImages(images);
	}

	public static Product create(UUID id, Category category, String name, String description,
			String brand, BigDecimal price, BigDecimal promotionalPrice,
			List<ProductVariant> variants, Instant now) {
		return create(id, category, name, description, brand, price, promotionalPrice, List.of(), variants, now);
	}

	public static Product create(UUID id, Category category, String name, String description,
			String brand, BigDecimal price, BigDecimal promotionalPrice, Collection<String> tags,
			List<ProductVariant> variants, Instant now) {
		return new Product(id, category, name, description, brand, price, promotionalPrice,
				tags, true, false, now, now, 0, variants, List.of());
	}

	public static Product restore(UUID id, Category category, String name, String description,
			String brand, BigDecimal price, BigDecimal promotionalPrice, boolean active,
			boolean featured, Instant createdAt, Instant updatedAt, long version,
			List<ProductVariant> variants, List<ProductImage> images) {
		return restore(id, category, name, description, brand, price, promotionalPrice, List.of(), active,
				featured, createdAt, updatedAt, version, variants, images);
	}

	public static Product restore(UUID id, Category category, String name, String description,
			String brand, BigDecimal price, BigDecimal promotionalPrice, Collection<String> tags, boolean active,
			boolean featured, Instant createdAt, Instant updatedAt, long version,
			List<ProductVariant> variants, List<ProductImage> images) {
		return new Product(id, category, name, description, brand, price, promotionalPrice,
				tags, active, featured, createdAt, updatedAt, version, variants, images);
	}

	public void update(Category category, String name, String description, String brand,
			BigDecimal price, BigDecimal promotionalPrice, Instant now) {
		update(category, name, description, brand, price, promotionalPrice, tags, now);
	}

	public void update(Category category, String name, String description, String brand,
			BigDecimal price, BigDecimal promotionalPrice, Collection<String> tags, Instant now) {
		Category candidateCategory = Objects.requireNonNull(category, "Product category is required");
		if (active && !candidateCategory.publiclyVisible()) {
			throw new DomainValidationException("Active product requires an active category hierarchy");
		}
		String candidateName = TextValues.required(name, 180, "Product name");
		String candidateDescription = optionalDescription(description);
		String candidateBrand = TextValues.optional(brand, 120, "Product brand");
		Prices candidatePrices = validatePrices(price, promotionalPrice);
		Set<String> candidateTags = normalizeTags(tags);
		requireMutationTime(now);
		this.category = candidateCategory;
		this.name = candidateName;
		this.description = candidateDescription;
		this.brand = candidateBrand;
		this.price = candidatePrices.regular();
		this.promotionalPrice = candidatePrices.promotional();
		this.tags = candidateTags;
		updatedAt = now;
	}

	public void activate(Instant now) {
		if (active) {
			return;
		}
		if (!category.publiclyVisible()) {
			throw new DomainValidationException("Product cannot be activated under an inactive category hierarchy");
		}
		if (variants.stream().noneMatch(ProductVariant::active)) {
			throw new ProductVariantConflictException("Product requires at least one active variant");
		}
		requireMutationTime(now);
		active = true;
		updatedAt = now;
	}

	public void deactivate(Instant now) {
		if (active) {
			requireMutationTime(now);
			active = false;
			updatedAt = now;
		}
	}

	public void setFeatured(boolean featured, Instant now) {
		if (this.featured != featured) {
			requireMutationTime(now);
			this.featured = featured;
			updatedAt = now;
		}
	}

	public void addVariant(ProductVariant variant, Instant now) {
		Objects.requireNonNull(variant, "Product variant is required");
		if (!id.equals(variant.productId())) {
			throw new DomainValidationException("Variant belongs to another product");
		}
		requireVariantUniqueness(variant, variants);
		requireMutationTime(now);
		variants.add(variant);
		ensurePrimaryVariant();
		updatedAt = now;
	}

	public ProductVariant removeVariant(UUID variantId, Instant now) {
		ProductVariant removed = variant(variantId);
		if (variants.size() == 1) {
			throw new ProductVariantConflictException("The last product variant cannot be removed");
		}
		requireMutationTime(now);
		variants.remove(removed);
		if (removed.primary()) {
			variants.getFirst().markPrimary();
		}
		updatedAt = now;
		return removed;
	}

	public void activateVariant(UUID variantId, Instant now) {
		ProductVariant variant = variant(variantId);
		if (!variant.active()) {
			requireMutationTime(now);
			variant.activate();
			updatedAt = now;
		}
	}

	public void deactivateVariant(UUID variantId, Instant now) {
		ProductVariant variant = variant(variantId);
		if (!variant.active()) {
			return;
		}
		if (variants.stream().filter(ProductVariant::active).count() == 1) {
			throw new ProductVariantConflictException("The last active variant cannot be deactivated");
		}
		requireMutationTime(now);
		variant.deactivate();
		updatedAt = now;
	}

	public void addImage(ProductImage image, Instant now) {
		Objects.requireNonNull(image, "Product image is required");
		if (!id.equals(image.productId())) {
			throw new DomainValidationException("Image belongs to another product");
		}
		if (images.stream().anyMatch(existing -> existing.id().equals(image.id()))) {
			throw new DomainValidationException("Image id is already registered");
		}
		if (images.stream().anyMatch(existing -> existing.position() == image.position())) {
			throw new DomainValidationException("Image position is already occupied");
		}
		requireMutationTime(now);
		if (images.isEmpty()) {
			image.markPrimary();
		}
		images.add(image);
		updatedAt = now;
	}

	public void setPrimaryImage(UUID imageId, Instant now) {
		ProductImage selected = image(imageId);
		if (selected.primary()) {
			return;
		}
		requireMutationTime(now);
		images.forEach(ProductImage::clearPrimary);
		selected.markPrimary();
		updatedAt = now;
	}

	public void updateImage(UUID imageId, String url, Instant now) {
		ProductImage image = image(imageId);
		requireMutationTime(now);
		image.updateUrl(url);
		updatedAt = now;
	}

	public ProductImage removeImage(UUID imageId, Instant now) {
		ProductImage removed = image(imageId);
		requireMutationTime(now);
		images.remove(removed);
		if (removed.primary() && !images.isEmpty()) {
			images.stream().min(Comparator.comparingInt(ProductImage::position)).orElseThrow().markPrimary();
		}
		updatedAt = now;
		return removed;
	}

	public void reorderImages(List<UUID> orderedImageIds, Instant now) {
		if (orderedImageIds == null || orderedImageIds.size() != images.size()
				|| new HashSet<>(orderedImageIds).size() != images.size()
				|| !orderedImageIds.containsAll(images.stream().map(ProductImage::id).toList())) {
			throw new DomainValidationException("Image order must contain every image exactly once");
		}
		requireMutationTime(now);
		for (int position = 0; position < orderedImageIds.size(); position++) {
			image(orderedImageIds.get(position)).setPosition(position);
		}
		updatedAt = now;
	}

	public BigDecimal effectivePrice(UUID variantId) {
		ProductVariant variant = variant(variantId);
		if (variant.price() != null) {
			return variant.price();
		}
		return promotionalPrice != null ? promotionalPrice : price;
	}

	public boolean sellable(UUID variantId, Stock stock) {
		ProductVariant variant = variant(variantId);
		return active && category.publiclyVisible() && variant.active()
				&& stock != null && variant.id().equals(stock.productVariantId()) && stock.availableQuantity() > 0;
	}

	public ProductVariant variant(UUID variantId) {
		Objects.requireNonNull(variantId, "Variant id is required");
		return variants.stream().filter(candidate -> candidate.id().equals(variantId)).findFirst()
				.orElseThrow(() -> new DomainValidationException("Variant does not belong to product"));
	}

	public ProductImage image(UUID imageId) {
		Objects.requireNonNull(imageId, "Image id is required");
		return images.stream().filter(candidate -> candidate.id().equals(imageId)).findFirst()
				.orElseThrow(() -> new DomainValidationException("Image does not belong to product"));
	}

	private ArrayList<ProductVariant> validateVariants(Collection<ProductVariant> source) {
		if (source == null || source.isEmpty()) {
			throw new ProductVariantConflictException("Product requires at least one variant");
		}
		ArrayList<ProductVariant> copy = new ArrayList<>();
		for (ProductVariant variant : source) {
			Objects.requireNonNull(variant, "Product variants cannot contain null");
			if (!id.equals(variant.productId())) {
				throw new DomainValidationException("Variant belongs to another product");
			}
			requireVariantUniqueness(variant, copy);
			copy.add(variant);
		}
		return copy;
	}

	private void ensurePrimaryVariant() {
		long primaryCount = variants.stream().filter(ProductVariant::primary).count();
		if (primaryCount > 1) {
			throw new ProductVariantConflictException("A product can have only one primary variant");
		}
		if (primaryCount == 0) {
			variants.getFirst().markPrimary();
		}
	}

	private ArrayList<ProductImage> validateImages(Collection<ProductImage> source) {
		if (source == null) {
			throw new DomainValidationException("Product images are required");
		}
		ArrayList<ProductImage> copy = new ArrayList<>(source);
		Set<UUID> ids = new HashSet<>();
		Set<Integer> positions = new HashSet<>();
		for (ProductImage image : copy) {
			if (image == null || !id.equals(image.productId()) || !ids.add(image.id())
					|| !positions.add(image.position())) {
				throw new DomainValidationException("Product images are inconsistent");
			}
		}
		long primaryCount = copy.stream().filter(ProductImage::primary).count();
		if ((!copy.isEmpty() && primaryCount != 1) || primaryCount > 1) {
			throw new DomainValidationException("A product with images requires exactly one primary image");
		}
		return copy;
	}

	private static void requireVariantUniqueness(ProductVariant candidate, Collection<ProductVariant> existing) {
		boolean duplicate = existing.stream().anyMatch(variant -> variant.id().equals(candidate.id())
				|| variant.sku().equals(candidate.sku())
				|| candidate.barcode() != null && candidate.barcode().equals(variant.barcode()));
		if (duplicate) {
			throw new ProductVariantConflictException("Variant id, SKU and barcode must be unique");
		}
	}

	private void setPrices(BigDecimal price, BigDecimal promotionalPrice) {
		Prices prices = validatePrices(price, promotionalPrice);
		this.price = prices.regular();
		this.promotionalPrice = prices.promotional();
	}

	private static Prices validatePrices(BigDecimal price, BigDecimal promotionalPrice) {
		BigDecimal normalizedPrice = MoneyValues.nonNegative(price, "Product price");
		BigDecimal normalizedPromotion = promotionalPrice == null ? null
				: MoneyValues.nonNegative(promotionalPrice, "Product promotional price");
		if (normalizedPromotion != null && normalizedPromotion.compareTo(normalizedPrice) > 0) {
			throw new DomainValidationException("Product promotional price cannot exceed regular price");
		}
		return new Prices(normalizedPrice, normalizedPromotion);
	}

	private record Prices(BigDecimal regular, BigDecimal promotional) {}

	private static String optionalDescription(String value) {
		return TextValues.optional(value, 10_000, "Product description");
	}

	private static Set<String> normalizeTags(Collection<String> source) {
		if (source == null || source.isEmpty()) {
			return Set.of();
		}
		if (source.size() > 20) {
			throw new DomainValidationException("Product supports at most 20 tags");
		}
		Set<String> normalized = new LinkedHashSet<>();
		for (String tag : source) {
			String value = TextValues.required(tag, 50, "Product tag").toLowerCase(java.util.Locale.ROOT);
			normalized.add(value);
		}
		return Set.copyOf(normalized);
	}

	private void requireMutationTime(Instant now) {
		Objects.requireNonNull(now, "Current timestamp is required");
		if (now.isBefore(updatedAt)) {
			throw new DomainValidationException("Product update timestamp cannot move backwards");
		}
	}

	public UUID id() { return id; }
	public Category category() { return category; }
	public UUID categoryId() { return category.id(); }
	public String name() { return name; }
	public String description() { return description; }
	public String brand() { return brand; }
	public BigDecimal price() { return price; }
	public BigDecimal promotionalPrice() { return promotionalPrice; }
	public Set<String> tags() { return Set.copyOf(tags); }
	public boolean active() { return active; }
	public boolean featured() { return featured; }
	public Instant createdAt() { return createdAt; }
	public Instant updatedAt() { return updatedAt; }
	public long version() { return version; }
	public List<ProductVariant> variants() { return List.copyOf(variants); }
	public List<ProductImage> images() { return List.copyOf(images); }
}
