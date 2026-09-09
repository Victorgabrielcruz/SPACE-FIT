package com.spacefit.storefrontcontent.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StorefrontValueObjectsTest {

	@Test
	void publicationWindowUsesInclusiveStartAndExclusiveEnd() {
		Instant from = Instant.parse("2026-09-08T10:00:00Z");
		Instant until = Instant.parse("2026-09-08T11:00:00Z");
		PublicationWindow window = new PublicationWindow(from, until);

		assertTrue(window.includes(from));
		assertTrue(window.includes(until.minusNanos(1)));
		assertFalse(window.includes(until));
		assertThrows(InvalidPublicationWindowException.class, () -> new PublicationWindow(until, from));
		assertThrows(InvalidPublicationWindowException.class, () -> new PublicationWindow(from, from));
	}

	@Test
	void validatesFocalPointBounds() {
		assertEquals(new FocalPoint(50, 50), FocalPoint.centered());
		assertThrows(DomainValidationException.class, () -> new FocalPoint(-1, 50));
		assertThrows(DomainValidationException.class, () -> new FocalPoint(50, 101));
	}

	@Test
	void rejectsExecutableMarkupAndUnsafeUnicodeFromEditorialText() {
		assertThrows(DomainValidationException.class,
				() -> TextValues.required("<script>alert(1)</script>", 160, "Title"));
		assertThrows(DomainValidationException.class,
				() -> TextValues.required("javascript:alert(1)", 160, "Title"));
		assertThrows(DomainValidationException.class,
				() -> TextValues.required("safe\u202Eevil", 160, "Title"));
	}

	@Test
	void contentLinkEnforcesShapeSafePathsAndAllowlist() {
		UUID productId = UUID.randomUUID();
		ContentLink product = ContentLink.product(productId, " Comprar ");

		assertEquals(productId, product.targetId());
		assertEquals("Comprar", product.ctaLabel());
		assertEquals("/products/item-1",
				ContentLink.internalPath(" /products/item-1 ", "Ver produto").internalPath());
		assertEquals("/campaigns/summer", ContentLink.internalPath(
				"/campaigns/summer", "Ver campanha", Set.of("/campaigns")).internalPath());

		assertThrows(InvalidContentLinkException.class,
				() -> new ContentLink(ContentLinkType.NONE, productId, null, null));
		assertThrows(InvalidContentLinkException.class,
				() -> ContentLink.product(productId, null));
		assertThrows(InvalidContentLinkException.class,
				() -> ContentLink.internalPath("https://evil.test", "Abrir"));
		assertThrows(InvalidContentLinkException.class,
				() -> ContentLink.internalPath("/admin/users", "Abrir"));
		assertThrows(InvalidContentLinkException.class,
				() -> ContentLink.internalPath("/products/<script>", "Abrir"));
		assertThrows(InvalidContentLinkException.class,
				() -> ContentLink.internalPath("/products/\u202Eitem", "Abrir"));
	}
}
