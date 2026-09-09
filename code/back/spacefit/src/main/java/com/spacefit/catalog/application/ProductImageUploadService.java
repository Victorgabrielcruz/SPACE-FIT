package com.spacefit.catalog.application;

import com.spacefit.catalog.application.model.ImageUploadCommand;
import com.spacefit.catalog.application.model.ImageView;
import com.spacefit.catalog.application.port.CatalogImageStorage;
import com.spacefit.catalog.application.port.CatalogImageStorage.StoredImage;
import com.spacefit.catalog.application.port.CatalogImageStorage.StoredImageContent;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.Objects;
import java.util.UUID;

public class ProductImageUploadService {

	private final ProductApplicationService products;
	private final CatalogImageStorage storage;
	private final long maximumSize;

	public ProductImageUploadService(ProductApplicationService products, CatalogImageStorage storage,
			long maximumSize) {
		this.products = products;
		this.storage = storage;
		this.maximumSize = maximumSize;
	}

	@PreAuthorize(CatalogPermissions.HAS_IMAGE_MANAGE)
	public ImageView upload(UUID productId, ImageUploadCommand command) {
		Objects.requireNonNull(command, "Image upload command is required");
		CatalogImageUploadValidator.validate(command.contentType(), command.content(), maximumSize);
		StoredImage stored = storage.store(productId, command.contentType(), command.content());
		try {
			return products.addImage(productId, stored.url(), command.position());
		} catch (RuntimeException exception) {
			try {
				storage.delete(stored);
			} catch (RuntimeException cleanupFailure) {
				exception.addSuppressed(cleanupFailure);
			}
			throw exception;
		}
	}

	public StoredImageContent read(UUID storageId) {
		return storage.read(storageId);
	}

}
