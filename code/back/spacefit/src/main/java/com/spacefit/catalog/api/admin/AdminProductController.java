package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.api.common.PageResponse;
import com.spacefit.catalog.application.CatalogQueryService;
import com.spacefit.catalog.application.ProductApplicationService;
import com.spacefit.catalog.application.model.PageRequest;
import com.spacefit.catalog.application.model.ProductSearchCriteria;
import com.spacefit.catalog.application.model.ProductSortField;
import com.spacefit.catalog.application.model.SortDirection;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/admin")
public class AdminProductController {

	private final ProductApplicationService products;
	private final CatalogQueryService queries;

	public AdminProductController(ProductApplicationService products, CatalogQueryService queries) {
		this.products = products;
		this.queries = queries;
	}

	@GetMapping("/products")
	@PreAuthorize("hasAuthority('CATALOG_READ')")
	public PageResponse<AdminProductResponse> search(@RequestParam(required = false) String query,
			@RequestParam(required = false) UUID categoryId, @RequestParam(required = false) Boolean active,
			@RequestParam(required = false) Boolean featured,
			@RequestParam(defaultValue = "CREATED_AT") ProductSortField sortBy,
			@RequestParam(defaultValue = "DESC") SortDirection sortDirection,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return PageResponse.from(products.search(new ProductSearchCriteria(query, categoryId, active, featured,
				sortBy, sortDirection),
				new PageRequest(page, size)), AdminProductResponse::from);
	}

	@GetMapping("/products/summary")
	@PreAuthorize("hasAuthority('CATALOG_READ')")
	public AdminCatalogSummaryResponse summary() {
		return AdminCatalogSummaryResponse.from(products.summary());
	}

	@GetMapping("/products/{productId}")
	@PreAuthorize("hasAuthority('CATALOG_READ')")
	public AdminProductResponse get(@PathVariable UUID productId) {
		return AdminProductResponse.from(products.get(productId));
	}

	@PostMapping("/products")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAuthority('PRODUCT_CREATE')")
	public AdminProductResponse create(@Valid @RequestBody CreateProductRequest request) {
		return AdminProductResponse.from(products.create(request.toCommand()));
	}

	@PostMapping("/products/{productId}/duplicate")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAuthority('PRODUCT_CREATE')")
	public AdminProductResponse duplicate(@PathVariable UUID productId,
			@Valid @RequestBody(required = false) DuplicateProductRequest request) {
		return AdminProductResponse.from(products.duplicate(productId, request == null ? null : request.name()));
	}

	@DeleteMapping("/products/{productId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@PreAuthorize("hasAuthority('PRODUCT_DELETE')")
	public void delete(@PathVariable UUID productId) {
		products.delete(productId);
	}

	@PutMapping("/products/{productId}")
	@PreAuthorize("hasAuthority('PRODUCT_UPDATE')")
	public AdminProductResponse update(@PathVariable UUID productId,
			@Valid @RequestBody UpdateProductRequest request) {
		return AdminProductResponse.from(products.update(productId, request.toCommand()));
	}

	@PatchMapping("/products/{productId}/status")
	@PreAuthorize("(T(java.lang.Boolean).TRUE.equals(#request.active) && hasAuthority('PRODUCT_ACTIVATE')) || "
			+ "(T(java.lang.Boolean).FALSE.equals(#request.active) && hasAuthority('PRODUCT_DEACTIVATE'))")
	public AdminProductResponse status(@PathVariable UUID productId,
			@Valid @RequestBody ProductStatusRequest request) {
		return AdminProductResponse.from(products.setActive(productId, request.active()));
	}

	@PatchMapping("/products/{productId}/featured")
	@PreAuthorize("hasAuthority('PRODUCT_UPDATE')")
	public AdminProductResponse featured(@PathVariable UUID productId,
			@Valid @RequestBody ProductFeaturedRequest request) {
		return AdminProductResponse.from(products.setFeatured(productId, request.featured()));
	}

	@PostMapping("/products/{productId}/variants")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAuthority('VARIANT_MANAGE')")
	public AdminVariantResponse addVariant(@PathVariable UUID productId,
			@Valid @RequestBody CreateVariantRequest request) {
		return AdminVariantResponse.from(products.addVariant(productId, request.toInput()));
	}

	@PutMapping("/variants/{variantId}")
	@PreAuthorize("hasAuthority('VARIANT_MANAGE')")
	public AdminVariantResponse updateVariant(@PathVariable UUID variantId,
			@Valid @RequestBody UpdateVariantRequest request) {
		return AdminVariantResponse.from(products.updateVariant(variantId, request.toInput()));
	}

	@DeleteMapping("/variants/{variantId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@PreAuthorize("hasAuthority('VARIANT_MANAGE')")
	public void deleteVariant(@PathVariable UUID variantId) {
		products.removeVariant(variantId);
	}

	@PatchMapping("/variants/{variantId}/status")
	@PreAuthorize("hasAuthority('VARIANT_MANAGE')")
	public AdminVariantResponse variantStatus(@PathVariable UUID variantId,
			@Valid @RequestBody VariantStatusRequest request) {
		return AdminVariantResponse.from(products.setVariantActive(variantId, request.active()));
	}

	@GetMapping("/variants/by-sku/{sku}")
	@PreAuthorize("hasAuthority('CATALOG_READ')")
	public AdminVariantResponse bySku(@PathVariable String sku) {
		return AdminVariantResponse.from(queries.findVariant(sku));
	}
}
