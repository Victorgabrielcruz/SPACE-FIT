package com.spacefit.storefrontcontent.infrastructure.storage;

import com.spacefit.storefrontcontent.application.InvalidMediaContentException;
import com.spacefit.storefrontcontent.infrastructure.observability.StorefrontContentMetrics;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Documenta os cenários automatizados de {@code S3StorefrontMediaStorageTest}. */
class S3StorefrontMediaStorageTest {

	/** Verifica o comportamento descrito pelo cenário {@code validatesDecodesHashesAndStoresUnderAnExclusiveServerGeneratedPrefix}. */
	@Test
	void validatesDecodesHashesAndStoresUnderAnExclusiveServerGeneratedPrefix() throws IOException {
		S3Client s3 = mock(S3Client.class);
		when(s3.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
				.thenReturn(PutObjectResponse.builder().build());
		byte[] png = png(24, 12);
		var storage = storage(s3, 1024 * 1024, 100, 100);

		var result = storage.store(UUID.randomUUID(), "../../ignored.png", "image/png", png);

		assertEquals(24, result.width());
		assertEquals(12, result.height());
		assertEquals(64, result.sha256().length());
		assertTrue(result.storageId().matches("[0-9a-f-]{36}\\.png"));
		ArgumentCaptor<PutObjectRequest> request = ArgumentCaptor.forClass(PutObjectRequest.class);
		verify(s3).putObject(request.capture(), any(RequestBody.class));
		assertEquals("storefront-content/" + result.storageId(), request.getValue().key());
		assertNull(request.getValue().acl());
	}

	/** Verifica o comportamento descrito pelo cenário {@code rejectsSpoofedOversizedAndOverDimensionedContentBeforeS3}. */
	@Test
	void rejectsSpoofedOversizedAndOverDimensionedContentBeforeS3() throws IOException {
		S3Client s3 = mock(S3Client.class);
		var storage = storage(s3, 16, 10, 10);

		assertThrows(InvalidMediaContentException.class,
				() -> storage.store(UUID.randomUUID(), "x.png", "image/png", new byte[] {1, 2, 3}));
		var dimensionLimited = storage(s3, 1024 * 1024, 10, 10);
		assertThrows(InvalidMediaContentException.class,
				() -> dimensionLimited.store(UUID.randomUUID(), "x.png", "image/png", png(20, 20)));
		verify(s3, never()).putObject(any(PutObjectRequest.class), any(RequestBody.class));
	}

	/** Verifica o comportamento descrito pelo cenário {@code storage}. */
	private static S3StorefrontMediaStorage storage(S3Client s3, long maximumSize,
			int maximumWidth, int maximumHeight) {
		return new S3StorefrontMediaStorage(s3, "private-media", maximumSize,
				maximumWidth, maximumHeight,
				new StorefrontContentMetrics(new SimpleMeterRegistry()));
	}

	/** Verifica o comportamento descrito pelo cenário {@code png}. */
	private static byte[] png(int width, int height) throws IOException {
		ByteArrayOutputStream output = new ByteArrayOutputStream();
		ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB), "png", output);
		return output.toByteArray();
	}
}
