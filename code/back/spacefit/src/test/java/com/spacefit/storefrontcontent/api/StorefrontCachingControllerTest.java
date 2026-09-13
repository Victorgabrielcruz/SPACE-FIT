package com.spacefit.storefrontcontent.api;

import com.spacefit.storefrontcontent.application.StorefrontHomeApplicationService;
import com.spacefit.storefrontcontent.application.StorefrontMediaApplicationService;
import com.spacefit.storefrontcontent.application.model.StorefrontHomeView;
import com.spacefit.storefrontcontent.application.port.StorefrontHomeCache;
import com.spacefit.storefrontcontent.application.port.StorefrontMediaStorage;
import com.spacefit.storefrontcontent.infrastructure.config.StorefrontContentProperties;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Documenta os cenários automatizados de {@code StorefrontCachingControllerTest}. */
class StorefrontCachingControllerTest {

	/** Verifica o comportamento descrito pelo cenário {@code returnsHomeEtagAndHonorsIfNoneMatchWith304}. */
	@Test
	void returnsHomeEtagAndHonorsIfNoneMatchWith304() {
		StorefrontHomeApplicationService homes = mock(StorefrontHomeApplicationService.class);
		StorefrontHomeView home = new StorefrontHomeView(Instant.EPOCH, false, List.of(), List.of());
		when(homes.getPublicStorefrontHomeResource()).thenReturn(
				new StorefrontHomeCache.Entry("\"home-hash\"", home));
		StorefrontHomeController controller = new StorefrontHomeController(homes,
				new StorefrontContentProperties());

		var fresh = controller.home(null);
		var unchanged = controller.home("\"home-hash\"");

		assertEquals(HttpStatus.OK, fresh.getStatusCode());
		assertEquals(StorefrontHomeResponse.from(home), fresh.getBody());
		assertEquals("\"home-hash\"", fresh.getHeaders().getETag());
		assertEquals(HttpStatus.NOT_MODIFIED, unchanged.getStatusCode());
		assertNull(unchanged.getBody());
	}

	/** Verifica o comportamento descrito pelo cenário {@code returnsImmutableMediaAndHonorsItsContentHash}. */
	@Test
	void returnsImmutableMediaAndHonorsItsContentHash() {
		StorefrontMediaApplicationService media = mock(StorefrontMediaApplicationService.class);
		UUID mediaId = UUID.randomUUID();
		when(media.readPublic(mediaId)).thenReturn(new StorefrontMediaStorage.StoredMediaContent(
				"image/png", new byte[] {1, 2}, "a".repeat(64)));
		StorefrontMediaContentController controller = new StorefrontMediaContentController(media);

		var fresh = controller.content(mediaId, null);
		var unchanged = controller.content(mediaId, "\"" + "a".repeat(64) + "\"");

		assertEquals(HttpStatus.OK, fresh.getStatusCode());
		String cacheControl = fresh.getHeaders().getFirst(HttpHeaders.CACHE_CONTROL);
		assertTrue(cacheControl.contains("max-age=31536000"));
		assertTrue(cacheControl.contains("public"));
		assertTrue(cacheControl.contains("immutable"));
		assertEquals(HttpStatus.NOT_MODIFIED, unchanged.getStatusCode());
	}
}
