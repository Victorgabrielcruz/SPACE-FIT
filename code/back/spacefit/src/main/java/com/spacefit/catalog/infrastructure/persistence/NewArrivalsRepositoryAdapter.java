package com.spacefit.catalog.infrastructure.persistence;

import com.spacefit.catalog.StorefrontImageView;
import com.spacefit.catalog.StorefrontCategoryView;
import com.spacefit.catalog.StorefrontProductView;
import com.spacefit.catalog.StorefrontVariantView;
import com.spacefit.catalog.application.port.NewArrivalsRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.UUID;

@Repository
class NewArrivalsRepositoryAdapter implements NewArrivalsRepository {

	private final SpringDataNewArrivalsRepository products;

	NewArrivalsRepositoryAdapter(SpringDataNewArrivalsRepository products) {
		this.products = products;
	}

	@Override
	@Transactional(readOnly = true)
	public List<StorefrontProductView> findSellableProducts(Instant createdFrom,
			Instant referenceTime, int limit) {
		return products(products.findSellableProducts(createdFrom, referenceTime, limit));
	}

	@Override
	@Transactional(readOnly = true)
	public List<StorefrontProductView> findSellableProductsByIds(Collection<UUID> productIds,
			Instant referenceTime) {
		if (productIds.isEmpty()) return List.of();
		return products(products.findSellableProductsByIds(productIds, referenceTime));
	}

	@Override
	@Transactional(readOnly = true)
	public List<StorefrontCategoryView> findPublicCategoriesByIds(Collection<UUID> categoryIds) {
		if (categoryIds.isEmpty()) return List.of();
		return categories(products.findPublicCategoriesByIds(categoryIds));
	}

	@Override
	@Transactional(readOnly = true)
	public List<StorefrontCategoryView> findPublicCategories() {
		return categories(products.findPublicCategories());
	}

	private static List<StorefrontCategoryView> categories(List<StorefrontCategoryRowProjection> rows) {
		return rows.stream().map(row -> new StorefrontCategoryView(row.getCategoryId(), row.getCategoryName(),
				row.getPublicPath(), row.getImageUrl(), row.getImageAlt(), row.getParentId(),
				row.getCategoryPosition())).toList();
	}

	private static List<StorefrontProductView> products(List<NewArrivalRowProjection> rows) {
		Map<UUID, ProductProjectionBuilder> grouped = new LinkedHashMap<>();
		for (NewArrivalRowProjection row : rows) {
			grouped.computeIfAbsent(row.getProductId(), ignored -> new ProductProjectionBuilder(row)).add(row);
		}
		return grouped.values().stream().map(ProductProjectionBuilder::build).toList();
	}

	private static final class ProductProjectionBuilder {
		private final UUID id;
		private final UUID categoryId;
		private final String name;
		private final String description;
		private final String brand;
		private final BigDecimal price;
		private final BigDecimal promotionalPrice;
		private final boolean featured;
		private final TreeSet<String> tags = new TreeSet<>();
		private final Map<UUID, StorefrontVariantView> variants = new LinkedHashMap<>();
		private final Map<UUID, StorefrontImageView> images = new LinkedHashMap<>();

		private ProductProjectionBuilder(NewArrivalRowProjection row) {
			id = row.getProductId();
			categoryId = row.getCategoryId();
			name = row.getProductName();
			description = row.getProductDescription();
			brand = row.getProductBrand();
			price = row.getProductPrice();
			promotionalPrice = row.getPromotionalPrice();
			featured = row.getProductFeatured();
		}

		private void add(NewArrivalRowProjection row) {
			if (row.getProductTag() != null) {
				tags.add(row.getProductTag());
			}
			variants.putIfAbsent(row.getVariantId(), new StorefrontVariantView(row.getVariantId(),
					row.getVariantSku(), row.getVariantColor(), row.getVariantSize(),
					row.getVariantBarcode(), row.getVariantPrice()));
			if (row.getImageId() != null) {
				images.putIfAbsent(row.getImageId(), new StorefrontImageView(row.getImageId(),
						row.getImageUrl(), row.getImagePosition(), Boolean.TRUE.equals(row.getImagePrimary())));
			}
		}

		private StorefrontProductView build() {
			return new StorefrontProductView(id, categoryId, name, description, brand, price,
					promotionalPrice, featured, List.copyOf(tags), List.copyOf(variants.values()),
					List.copyOf(images.values()));
		}
	}
}
