package com.spacefit.catalog.application.port;

import com.spacefit.catalog.application.model.PageRequest;
import com.spacefit.catalog.application.model.PageResult;
import com.spacefit.catalog.application.model.ProductSearchCriteria;
import com.spacefit.catalog.application.model.CatalogSummaryView;
import com.spacefit.catalog.application.model.CategoryProductCount;
import com.spacefit.catalog.domain.product.Product;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Map;
import java.util.UUID;
import java.time.Instant;

public interface ProductRepository {

	Optional<Product> findById(UUID id);

	Optional<Product> findByIdForUpdate(UUID id);

	Optional<Product> findByVariantId(UUID variantId);

	Optional<Product> findByVariantIdForUpdate(UUID variantId);

	Optional<Product> findBySku(String normalizedSku);

	Optional<Product> findByBarcode(String normalizedBarcode);

	List<Product> findByVariantIds(Collection<UUID> variantIds);

	boolean existsActiveByCategoryId(UUID categoryId);
	boolean existsByCategoryId(UUID categoryId);
	Map<UUID, CategoryProductCount> countByCategoryIds(Collection<UUID> categoryIds);

	boolean existsSku(String normalizedSku, UUID excludedVariantId);

	boolean existsBarcode(String normalizedBarcode, UUID excludedVariantId);

	Product save(Product product);

	void clearPrimaryVariant(UUID variantId);

	void delete(Product product);

	CatalogSummaryView summary(Instant createdFrom);

	PageResult<Product> search(ProductSearchCriteria criteria, PageRequest pageRequest);
}
