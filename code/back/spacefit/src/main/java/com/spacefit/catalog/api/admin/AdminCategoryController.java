package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.CategoryApplicationService;
import com.spacefit.catalog.application.CategoryImageUploadService;
import com.spacefit.catalog.application.model.CategoryImageUploadCommand;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

import java.util.List;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/admin/categories")
public class AdminCategoryController {

	private final CategoryApplicationService categories;
	private final CategoryImageUploadService imageUploads;

	public AdminCategoryController(CategoryApplicationService categories,
			CategoryImageUploadService imageUploads) {
		this.categories = categories;
		this.imageUploads = imageUploads;
	}

	@GetMapping
	@PreAuthorize("hasAuthority('CATALOG_READ')")
	public List<AdminCategoryResponse> list() {
		return categories.list(false).stream().map(AdminCategoryResponse::from).toList();
	}

	@GetMapping("/tree")
	@PreAuthorize("hasAuthority('CATALOG_READ')")
	public List<AdminCategoryTreeResponse> tree() {
		return categories.tree(false).stream().map(AdminCategoryTreeResponse::from).toList();
	}

	@PutMapping("/order")
	@PreAuthorize("hasAuthority('CATEGORY_UPDATE')")
	public List<AdminCategoryResponse> reorder(@Valid @RequestBody ReorderCategoriesRequest request) {
		return categories.reorder(request.parentId(), request.orderedCategoryIds()).stream()
				.map(AdminCategoryResponse::from).toList();
	}

	@GetMapping("/{categoryId}")
	@PreAuthorize("hasAuthority('CATALOG_READ')")
	public AdminCategoryResponse get(@PathVariable UUID categoryId) {
		return AdminCategoryResponse.from(categories.get(categoryId));
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAuthority('CATEGORY_CREATE')")
	public AdminCategoryResponse create(@Valid @RequestBody CreateCategoryRequest request) {
		return AdminCategoryResponse.from(categories.create(request.toInput()));
	}

	@PutMapping("/{categoryId}")
	@PreAuthorize("hasAuthority('CATEGORY_UPDATE')")
	public AdminCategoryResponse update(@PathVariable UUID categoryId,
			@Valid @RequestBody UpdateCategoryRequest request) {
		return AdminCategoryResponse.from(categories.update(categoryId, request.toInput()));
	}

	@PostMapping(path = "/{categoryId}/image/upload", consumes = "multipart/form-data")
	@PreAuthorize("hasAuthority('CATEGORY_UPDATE')")
	public AdminCategoryResponse uploadImage(@PathVariable UUID categoryId,
			@RequestParam("file") MultipartFile file,
			@RequestParam("imageAlt") @NotBlank @Size(max = 180) String imageAlt) throws IOException {
		return AdminCategoryResponse.from(imageUploads.upload(categoryId,
				new CategoryImageUploadCommand(file.getContentType(), file.getBytes(), imageAlt)));
	}

	@PatchMapping("/{categoryId}/move")
	@PreAuthorize("hasAuthority('CATEGORY_UPDATE')")
	public AdminCategoryResponse move(@PathVariable UUID categoryId,
			@Valid @RequestBody MoveCategoryRequest request) {
		return AdminCategoryResponse.from(categories.move(categoryId, request.parentId()));
	}

	@PatchMapping("/{categoryId}/status")
	@PreAuthorize("(T(java.lang.Boolean).TRUE.equals(#request.active) && hasAuthority('CATEGORY_ACTIVATE')) || "
			+ "(T(java.lang.Boolean).FALSE.equals(#request.active) && hasAuthority('CATEGORY_DEACTIVATE'))")
	public AdminCategoryResponse status(@PathVariable UUID categoryId,
			@Valid @RequestBody CategoryStatusRequest request) {
		return AdminCategoryResponse.from(categories.setActive(categoryId, request.active()));
	}

	@DeleteMapping("/{categoryId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@PreAuthorize("hasAuthority('CATEGORY_DELETE')")
	public void delete(@PathVariable UUID categoryId) {
		categories.delete(categoryId);
	}
}
