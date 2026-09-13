package com.spacefit.storefrontcontent.domain.media;

import com.spacefit.storefrontcontent.domain.DomainValidationException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Documenta os cenários automatizados de {@code StorefrontMediaTest}. */
class StorefrontMediaTest {

	private static final Instant NOW = Instant.parse("2026-09-08T10:00:00Z");
	private static final UUID ACTOR = UUID.randomUUID();

	/** Verifica o comportamento descrito pelo cenário {@code normalizesSupportedMetadataAndProtectsReferencedMedia}. */
	@Test
	void normalizesSupportedMetadataAndProtectsReferencedMedia() {
		StorefrontMedia media = StorefrontMedia.create(UUID.randomUUID(), "opaque-id_1",
				" hero.png ", "IMAGE/PNG", 1024, 1440, 900, "a".repeat(64), NOW, ACTOR);

		assertEquals("hero.png", media.originalFileName());
		assertEquals("image/png", media.contentType());
		media.requireRemovable(false);
		assertThrows(StorefrontMediaInUseException.class, () -> media.requireRemovable(true));
	}

	/** Verifica o comportamento descrito pelo cenário {@code rejectsPathsUnsupportedContentAndInvalidDimensionsOrDigest}. */
	@Test
	void rejectsPathsUnsupportedContentAndInvalidDimensionsOrDigest() {
		assertThrows(DomainValidationException.class,
				() -> media("folder/object", "image/png", 1, 1, "a".repeat(64)));
		assertThrows(DomainValidationException.class,
				() -> media("opaque", "image/svg+xml", 1, 1, "a".repeat(64)));
		assertThrows(DomainValidationException.class,
				() -> media("opaque", "image/jpeg", 0, 1, "a".repeat(64)));
		assertThrows(DomainValidationException.class,
				() -> media("opaque", "image/jpeg", 1, 1, "not-a-digest"));
	}

	/** Verifica o comportamento descrito pelo cenário {@code media}. */
	private static StorefrontMedia media(String storageId, String contentType,
			int width, int height, String digest) {
		return StorefrontMedia.create(UUID.randomUUID(), storageId, "image.jpg", contentType,
				100, width, height, digest, NOW, ACTOR);
	}
}
