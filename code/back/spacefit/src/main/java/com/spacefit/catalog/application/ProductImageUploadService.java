package com.spacefit.catalog.application;

import com.spacefit.catalog.application.model.ImageUploadCommand;
import com.spacefit.catalog.application.model.ImageView;
import com.spacefit.catalog.application.port.CatalogImageStorage;
import com.spacefit.catalog.application.port.CatalogImageStorage.StoredImage;
import com.spacefit.catalog.application.port.CatalogImageStorage.StoredImageContent;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public class ProductImageUploadService {

	private static final Map<String, byte[]> SIGNATURES = Map.of(
			"image/jpeg", new byte[] {(byte) 0xff, (byte) 0xd8, (byte) 0xff},
			"image/png", new byte[] {(byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a});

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
		validate(command);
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

	private void validate(ImageUploadCommand command) {
		byte[] content = command.content();
		if (content == null || content.length == 0) {
			throw new InvalidImageUploadException("Image file is required");
		}
		if (content.length > maximumSize) {
			throw new InvalidImageUploadException("Image file exceeds the maximum allowed size");
		}
		byte[] signature = SIGNATURES.get(command.contentType());
		if (signature == null || !startsWith(content, signature)) {
			throw new InvalidImageUploadException("Only valid JPEG or PNG images are accepted");
		}
	}

	private static boolean startsWith(byte[] content, byte[] signature) {
		if (content.length < signature.length) return false;
		for (int index = 0; index < signature.length; index++) {
			if (content[index] != signature[index]) return false;
		}
		return true;
	}
}
