package com.spacefit.storefrontcontent.infrastructure.storage;

import com.spacefit.storefrontcontent.application.InvalidMediaContentException;
import com.spacefit.storefrontcontent.application.MediaTooLargeException;
import com.spacefit.storefrontcontent.application.StorefrontContentNotFoundException;
import com.spacefit.storefrontcontent.application.StorefrontMediaStorageException;
import com.spacefit.storefrontcontent.application.port.StorefrontMediaStorage;
import com.spacefit.storefrontcontent.infrastructure.observability.StorefrontContentMetrics;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;

/** Implementa o armazenamento privado de mídias no serviço compatível com Amazon S3. */
public final class S3StorefrontMediaStorage implements StorefrontMediaStorage {

	private static final String KEY_PREFIX = "storefront-content/";
	private static final Map<String, byte[]> SIGNATURES = Map.of(
			"image/jpeg", new byte[] {(byte) 0xff, (byte) 0xd8, (byte) 0xff},
			"image/png", new byte[] {(byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a});

	private final S3Client s3;
	private final String bucket;
	private final long maximumSize;
	private final int maximumWidth;
	private final int maximumHeight;
	private final StorefrontContentMetrics metrics;

	/** Inicializa o adapter com as dependências técnicas necessárias. */
	public S3StorefrontMediaStorage(S3Client s3, String bucket, long maximumSize,
			int maximumWidth, int maximumHeight, StorefrontContentMetrics metrics) {
		this.s3 = s3;
		this.bucket = bucket;
		this.maximumSize = maximumSize;
		this.maximumWidth = maximumWidth;
		this.maximumHeight = maximumHeight;
		this.metrics = metrics;
	}

	/** {@inheritDoc} */
	@Override
	public StoredMedia store(UUID mediaId, String originalFileName, String contentType, byte[] content) {
		ValidatedImage image = validate(contentType, content);
		String storageId = UUID.randomUUID() + extension(image.contentType());
		try {
			s3.putObject(PutObjectRequest.builder().bucket(bucket).key(key(storageId))
					.contentType(image.contentType()).contentLength((long) content.length)
					.metadata(Map.of("media-id", mediaId.toString(), "sha256", image.sha256()))
					.build(), RequestBody.fromBytes(content));
			return new StoredMedia(storageId, image.contentType(), content.length,
					image.width(), image.height(), image.sha256());
		} catch (S3Exception exception) {
			metrics.storageFailure("store");
			throw new StorefrontMediaStorageException("Could not store storefront media", exception);
		} catch (RuntimeException exception) {
			metrics.storageFailure("store");
			throw new StorefrontMediaStorageException("Could not store storefront media", exception);
		}
	}

	/** {@inheritDoc} */
	@Override
	public StoredMediaContent read(String storageId) {
		try {
			ResponseBytes<GetObjectResponse> object = s3.getObjectAsBytes(GetObjectRequest.builder()
					.bucket(bucket).key(key(storageId)).build());
			return new StoredMediaContent(object.response().contentType(), object.asByteArray(),
					object.response().metadata().get("sha256"));
		} catch (NoSuchKeyException exception) {
			throw new StorefrontContentNotFoundException("Storefront media content");
		} catch (S3Exception exception) {
			if (exception.statusCode() == 404) throw new StorefrontContentNotFoundException("Storefront media content");
			metrics.storageFailure("read");
			throw new StorefrontMediaStorageException("Could not read storefront media", exception);
		} catch (RuntimeException exception) {
			metrics.storageFailure("read");
			throw new StorefrontMediaStorageException("Could not read storefront media", exception);
		}
	}

	/** {@inheritDoc} */
	@Override
	public void delete(String storageId) {
		try {
			s3.deleteObject(request -> request.bucket(bucket).key(key(storageId)));
		} catch (S3Exception exception) {
			metrics.storageFailure("delete");
			throw new StorefrontMediaStorageException("Could not remove storefront media", exception);
		} catch (RuntimeException exception) {
			metrics.storageFailure("delete");
			throw new StorefrontMediaStorageException("Could not remove storefront media", exception);
		}
	}

	/** Valida a coerência e a presença das propriedades obrigatórias. */
	private ValidatedImage validate(String claimedContentType, byte[] content) {
		if (content == null || content.length == 0) throw new InvalidMediaContentException("Media file is required");
		if (content.length > maximumSize) throw new MediaTooLargeException();
		byte[] signature = SIGNATURES.get(claimedContentType == null ? null : claimedContentType.toLowerCase(java.util.Locale.ROOT));
		if (signature == null || !startsWith(content, signature)) throw new InvalidMediaContentException("Only valid JPEG or PNG media is accepted");
		try {
			BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(content));
			if (decoded == null) throw new InvalidMediaContentException("Media could not be decoded");
			if (decoded.getWidth() > maximumWidth || decoded.getHeight() > maximumHeight) {
				throw new InvalidMediaContentException("Media dimensions exceed the configured limit");
			}
			return new ValidatedImage(claimedContentType.toLowerCase(java.util.Locale.ROOT),
					decoded.getWidth(), decoded.getHeight(), sha256(content));
		} catch (IOException exception) {
			throw new InvalidMediaContentException("Media could not be decoded");
		}
	}

	/** Executa a operação técnica {@code startsWith} conforme o contrato do adapter. */
	private static boolean startsWith(byte[] content, byte[] signature) {
		if (content.length < signature.length) return false;
		for (int index = 0; index < signature.length; index++) if (content[index] != signature[index]) return false;
		return true;
	}

	/** Retorna o valor persistido de {@code sha256}. */
	private static String sha256(byte[] content) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
		} catch (NoSuchAlgorithmException impossible) {
			throw new IllegalStateException("SHA-256 is unavailable", impossible);
		}
	}

	/** Executa a operação técnica {@code extension} conforme o contrato do adapter. */
	private static String extension(String contentType) { return "image/png".equals(contentType) ? ".png" : ".jpg"; }
	/** Executa a operação técnica {@code key} conforme o contrato do adapter. */
	private static String key(String storageId) { return KEY_PREFIX + storageId; }
	/** Representa um valor técnico imutável usado internamente pela infraestrutura. */
	private record ValidatedImage(String contentType, int width, int height, String sha256) {}
}
