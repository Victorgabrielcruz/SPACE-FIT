package com.spacefit.catalog.infrastructure.persistence;

import com.spacefit.catalog.application.model.PageRequest;
import com.spacefit.catalog.application.model.PageResult;
import com.spacefit.catalog.application.model.ProductSearchCriteria;
import com.spacefit.catalog.application.model.CatalogSummaryView;
import com.spacefit.catalog.application.model.CategoryProductCount;
import com.spacefit.catalog.application.model.SortDirection;
import com.spacefit.catalog.application.port.ProductRepository;
import com.spacefit.catalog.domain.product.Product;
import jakarta.persistence.criteria.JoinType;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.Optional;
import java.util.UUID;
import java.time.Instant;

@Repository
class ProductRepositoryAdapter implements ProductRepository {
	private final SpringDataProductRepository products;
	private final SpringDataCategoryRepository categories;
	ProductRepositoryAdapter(SpringDataProductRepository products, SpringDataCategoryRepository categories) { this.products = products; this.categories = categories; }

	@Override @Transactional(readOnly = true)
	public Optional<Product> findById(UUID id) { return products.findById(id).map(CatalogPersistenceMapper::toDomain); }
	@Override @Transactional
	public Optional<Product> findByIdForUpdate(UUID id) { return products.findByIdForUpdate(id).map(CatalogPersistenceMapper::toDomain); }
	@Override @Transactional(readOnly = true)
	public Optional<Product> findByVariantId(UUID variantId) { return products.findByVariantId(variantId).map(CatalogPersistenceMapper::toDomain); }
	@Override @Transactional
	public Optional<Product> findByVariantIdForUpdate(UUID variantId) { return products.findByVariantIdForUpdate(variantId).map(CatalogPersistenceMapper::toDomain); }
	@Override @Transactional(readOnly = true)
	public Optional<Product> findBySku(String sku) { return products.findBySku(sku).map(CatalogPersistenceMapper::toDomain); }
	@Override @Transactional(readOnly = true)
	public Optional<Product> findByBarcode(String barcode) { return products.findByBarcode(barcode).map(CatalogPersistenceMapper::toDomain); }
	@Override @Transactional(readOnly = true)
	public List<Product> findByVariantIds(Collection<UUID> ids) { return ids == null || ids.isEmpty() ? List.of() : products.findByVariantIds(ids).stream().map(CatalogPersistenceMapper::toDomain).toList(); }
	@Override @Transactional(readOnly = true)
	public boolean existsActiveByCategoryId(UUID categoryId) { return products.existsByCategoryIdAndActiveTrue(categoryId); }
	@Override @Transactional(readOnly = true)
	public boolean existsByCategoryId(UUID categoryId) { return products.existsByCategoryId(categoryId); }
	@Override @Transactional(readOnly = true)
	public Map<UUID, CategoryProductCount> countByCategoryIds(Collection<UUID> categoryIds) {
		if (categoryIds == null || categoryIds.isEmpty()) return Map.of();
		return products.countByCategoryIds(categoryIds).stream().collect(Collectors.toUnmodifiableMap(
				CategoryProductCountProjection::getCategoryId,
				row -> new CategoryProductCount(row.getTotal(), row.getActive())));
	}
	@Override @Transactional(readOnly = true)
	public boolean existsSku(String sku, UUID excludedVariantId) { return products.existsSku(sku, excludedVariantId); }
	@Override @Transactional(readOnly = true)
	public boolean existsBarcode(String barcode, UUID excludedVariantId) { return products.existsBarcode(barcode, excludedVariantId); }

	@Override @Transactional
	public Product save(Product product) {
		CategoryEntity category = categories.getReferenceById(product.categoryId());
		ProductEntity entity = products.findById(product.id()).map(existing -> {
			if (existing.version() != product.version()) throw new OptimisticLockingFailureException("Product was concurrently modified: " + product.id());
			existing.apply(product, category); return existing;
		}).orElseGet(() -> new ProductEntity(product, category));
		try { return CatalogPersistenceMapper.toDomain(products.saveAndFlush(entity)); }
		catch (DataIntegrityViolationException failure) { throw CatalogConstraintTranslator.translate(failure); }
	}

	@Override @Transactional
	public void clearPrimaryVariant(UUID variantId) {
		products.clearPrimaryVariant(variantId);
	}

	@Override @Transactional
	public void delete(Product product) {
		try {
			products.deleteById(product.id());
			products.flush();
		} catch (DataIntegrityViolationException failure) {
			throw CatalogConstraintTranslator.translate(failure);
		}
	}

	@Override @Transactional(readOnly = true)
	public CatalogSummaryView summary(Instant createdFrom) {
		return new CatalogSummaryView(products.count(), products.countByActiveTrue(),
				products.countByFeaturedTrue(), products.countVariants(), products.averagePrice(),
				products.countByCreatedAtGreaterThanEqual(createdFrom));
	}

	@Override @Transactional(readOnly = true)
	public PageResult<Product> search(ProductSearchCriteria criteria, PageRequest request) {
		Specification<ProductEntity> specification = Specification.unrestricted();
		if (criteria != null && criteria.query() != null && !criteria.query().isBlank()) {
			String value = "%" + criteria.query().strip().toLowerCase(Locale.ROOT) + "%";
				specification = specification.and((root, query, builder) -> {
				query.distinct(true);
				var variants = root.join("variants", JoinType.LEFT);
				jakarta.persistence.criteria.SetJoin<ProductEntity, String> tags =
						root.joinSet("tags", JoinType.LEFT);
				return builder.or(builder.like(builder.lower(root.get("name")), value),
						builder.like(builder.lower(root.get("brand")), value),
						builder.like(builder.lower(variants.get("sku")), value),
						builder.like(builder.lower(tags), value));
			});
		}
		if (criteria != null && criteria.categoryId() != null) {
			List<UUID> categoryIds = categories.findHierarchyIds(criteria.categoryId());
			specification = specification.and((root, query, builder) ->
					root.get("category").get("id").in(categoryIds));
		}
		if (criteria != null && criteria.active() != null) specification = specification.and((root, query, builder) -> builder.equal(root.get("active"), criteria.active()));
		if (criteria != null && criteria.featured() != null) specification = specification.and((root, query, builder) -> builder.equal(root.get("featured"), criteria.featured()));
		Sort.Direction direction = criteria != null && criteria.sortDirection() == SortDirection.ASC
				? Sort.Direction.ASC : Sort.Direction.DESC;
		String property = criteria == null ? "createdAt" : criteria.sortBy().property();
		var pageable = org.springframework.data.domain.PageRequest.of(request.page(), request.size(),
				Sort.by(direction, property).and(Sort.by(direction, "id")));
		Page<ProductEntity> result = products.findAll(specification, pageable);
		return new PageResult<>(result.getContent().stream().map(CatalogPersistenceMapper::toDomain).toList(), result.getNumber(), result.getSize(), result.getTotalElements());
	}
}
