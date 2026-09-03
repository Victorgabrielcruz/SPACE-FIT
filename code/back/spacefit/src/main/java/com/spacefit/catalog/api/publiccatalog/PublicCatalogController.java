package com.spacefit.catalog.api.publiccatalog;

import com.spacefit.catalog.api.common.PageResponse;
import com.spacefit.catalog.application.CatalogResourceNotFoundException;
import com.spacefit.catalog.application.CategoryApplicationService;
import com.spacefit.catalog.application.ProductApplicationService;
import com.spacefit.catalog.application.model.PageRequest;
import com.spacefit.catalog.application.model.ProductSearchCriteria;
import com.spacefit.catalog.application.model.ProductView;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1")
public class PublicCatalogController {

	private final CategoryApplicationService categories;
	private final ProductApplicationService products;

	public PublicCatalogController(CategoryApplicationService categories, ProductApplicationService products) {
		this.categories = categories;
		this.products = products;
	}

	@GetMapping("/categories")
	public List<PublicCategoryResponse> categories() {
		return categories.list(true).stream().map(PublicCategoryResponse::from).toList();
	}

	@GetMapping("/categories/tree")
	public List<PublicCategoryTreeResponse> categoryTree() {
		return categories.tree(true).stream().map(PublicCategoryTreeResponse::from).toList();
	}

	@GetMapping("/categories/{categoryId}")
	public PublicCategoryResponse category(@PathVariable UUID categoryId) {
		var category = categories.get(categoryId);
		if (!category.publiclyVisible()) {
			throw new CatalogResourceNotFoundException("Category", categoryId);
		}
		return PublicCategoryResponse.from(category);
	}

	@GetMapping("/products")
	public ResponseEntity<PageResponse<PublicProductResponse>> products(
			@RequestParam(required = false) String query,
			@RequestParam(required = false) UUID categoryId,
			@RequestParam(required = false) Boolean featured,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		var result = products.search(new ProductSearchCriteria(query, categoryId, true, featured),
				new PageRequest(page, size));
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(PageResponse.from(result, PublicProductResponse::from));
	}

	@GetMapping("/products/{productId}")
	public ResponseEntity<PublicProductResponse> product(@PathVariable UUID productId) {
		ProductView product = products.get(productId);
		if (!product.active()) {
			throw new CatalogResourceNotFoundException("Product", productId);
		}
		return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(PublicProductResponse.from(product));
	}
}
