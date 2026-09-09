package com.spacefit.catalog.application;

import com.spacefit.catalog.application.model.CategoryImageUploadCommand;
import com.spacefit.catalog.application.model.CategoryInput;
import com.spacefit.catalog.application.model.CategoryView;
import com.spacefit.catalog.application.port.CatalogImageStorage;
import com.spacefit.catalog.application.port.CatalogImageStorage.StoredImage;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.Objects;
import java.util.UUID;

public class CategoryImageUploadService {

	private final CategoryApplicationService categories;
	private final CatalogImageStorage storage;
	private final long maximumSize;

	public CategoryImageUploadService(CategoryApplicationService categories,
			CatalogImageStorage storage, long maximumSize) {
		this.categories = categories;
		this.storage = storage;
		this.maximumSize = maximumSize;
	}

	@PreAuthorize(CatalogPermissions.HAS_CATEGORY_UPDATE)
	public CategoryView upload(UUID categoryId, CategoryImageUploadCommand command) {
		Objects.requireNonNull(categoryId, "Category id is required");
		Objects.requireNonNull(command, "Category image upload command is required");
		CategoryView category = categories.get(categoryId);
		byte[] content = command.content();
		CatalogImageUploadValidator.validate(command.contentType(), content, maximumSize);
		StoredImage stored = storage.store(categoryId, command.contentType(), content);
		try {
			return categories.update(categoryId, new CategoryInput(category.name(), category.description(),
					stored.url(), command.imageAlt(), category.parentId()));
		} catch (RuntimeException exception) {
			try {
				storage.delete(stored);
			} catch (RuntimeException cleanupFailure) {
				exception.addSuppressed(cleanupFailure);
			}
			throw exception;
		}
	}
}
