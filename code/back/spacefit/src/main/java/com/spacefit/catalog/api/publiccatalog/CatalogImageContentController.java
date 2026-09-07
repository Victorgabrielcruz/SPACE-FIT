package com.spacefit.catalog.api.publiccatalog;

import com.spacefit.catalog.application.ProductImageUploadService;
import com.spacefit.catalog.application.port.CatalogImageStorage.StoredImageContent;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/catalog/image-content")
public class CatalogImageContentController {

	private final ProductImageUploadService uploads;

	public CatalogImageContentController(ProductImageUploadService uploads) {
		this.uploads = uploads;
	}

	@GetMapping("/{storageId}")
	public ResponseEntity<byte[]> content(@PathVariable UUID storageId) {
		StoredImageContent image = uploads.read(storageId);
		return ResponseEntity.ok()
				.contentType(MediaType.parseMediaType(image.contentType()))
				.cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePublic().immutable())
				.body(image.content());
	}
}
