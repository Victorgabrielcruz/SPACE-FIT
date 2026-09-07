package com.spacefit.catalog.infrastructure.storage;

import com.spacefit.catalog.application.CatalogImageStorageException;
import com.spacefit.catalog.application.CatalogResourceNotFoundException;
import com.spacefit.catalog.application.port.CatalogImageStorage;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.util.UUID;

public final class S3CatalogImageStorage implements CatalogImageStorage {

	private static final String KEY_PREFIX = "catalog/";
	private final S3Client s3;
	private final String bucket;
	private final String publicBaseUrl;

	public S3CatalogImageStorage(S3Client s3, String bucket, String publicBaseUrl) {
		this.s3 = s3;
		this.bucket = bucket;
		this.publicBaseUrl = publicBaseUrl.replaceAll("/+$", "");
	}

	@Override
	public StoredImage store(UUID productId, String contentType, byte[] content) {
		UUID storageId = UUID.randomUUID();
		try {
			s3.putObject(PutObjectRequest.builder()
					.bucket(bucket)
					.key(key(storageId))
					.contentType(contentType)
					.metadata(java.util.Map.of("product-id", productId.toString()))
					.build(), RequestBody.fromBytes(content));
			return new StoredImage(storageId, publicBaseUrl + "/" + storageId);
		} catch (S3Exception exception) {
			throw new CatalogImageStorageException("Could not store the catalog image", exception);
		}
	}

	@Override
	public StoredImageContent read(UUID storageId) {
		try {
			ResponseBytes<GetObjectResponse> object = s3.getObjectAsBytes(GetObjectRequest.builder()
					.bucket(bucket).key(key(storageId)).build());
			return new StoredImageContent(object.response().contentType(), object.asByteArray());
		} catch (NoSuchKeyException exception) {
			throw new CatalogResourceNotFoundException("Catalog image", storageId);
		} catch (S3Exception exception) {
			if (exception.statusCode() == 404) {
				throw new CatalogResourceNotFoundException("Catalog image", storageId);
			}
			throw new CatalogImageStorageException("Could not read the catalog image", exception);
		}
	}

	@Override
	public void delete(StoredImage image) {
		try {
			s3.deleteObject(request -> request.bucket(bucket).key(key(image.storageId())));
		} catch (S3Exception exception) {
			throw new CatalogImageStorageException("Could not remove the catalog image", exception);
		}
	}

	private static String key(UUID storageId) {
		return KEY_PREFIX + storageId;
	}
}
