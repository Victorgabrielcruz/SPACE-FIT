package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.ProductApplicationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/admin/products/{productId}/images")
public class AdminImageController {

	private final ProductApplicationService products;

	public AdminImageController(ProductApplicationService products) {
		this.products = products;
	}

	@GetMapping
	@PreAuthorize("hasAuthority('CATALOG_READ')")
	public List<AdminImageResponse> list(@PathVariable UUID productId) {
		return products.get(productId).images().stream().map(AdminImageResponse::from).toList();
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAuthority('IMAGE_MANAGE')")
	public AdminImageResponse add(@PathVariable UUID productId, @Valid @RequestBody AddImageRequest request) {
		return AdminImageResponse.from(products.addImage(productId, request.url(), request.position()));
	}

	@PutMapping("/{imageId}")
	@PreAuthorize("hasAuthority('IMAGE_MANAGE')")
	public AdminImageResponse update(@PathVariable UUID productId, @PathVariable UUID imageId,
			@Valid @RequestBody UpdateImageRequest request) {
		return AdminImageResponse.from(products.updateImage(productId, imageId, request.url()));
	}

	@PutMapping("/order")
	@PreAuthorize("hasAuthority('IMAGE_MANAGE')")
	public List<AdminImageResponse> reorder(@PathVariable UUID productId,
			@Valid @RequestBody ReorderImagesRequest request) {
		return products.reorderImages(productId, request.imageIds()).stream().map(AdminImageResponse::from).toList();
	}

	@PatchMapping("/{imageId}/primary")
	@PreAuthorize("hasAuthority('IMAGE_MANAGE')")
	public AdminImageResponse primary(@PathVariable UUID productId, @PathVariable UUID imageId) {
		return AdminImageResponse.from(products.setPrimaryImage(productId, imageId));
	}

	@DeleteMapping("/{imageId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@PreAuthorize("hasAuthority('IMAGE_MANAGE')")
	public void remove(@PathVariable UUID productId, @PathVariable UUID imageId) {
		products.removeImage(productId, imageId);
	}
}
