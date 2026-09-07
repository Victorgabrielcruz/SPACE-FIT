package com.spacefit.catalog.infrastructure.storage;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CatalogImageStoragePropertiesTest {

	@Test
	void acceptsLocalS3ConfigurationWithPlaceholderCredentials() {
		CatalogImageStorageProperties properties = validProperties();
		properties.getS3().setAccessKey("test");
		properties.getS3().setSecretKey("test");

		assertDoesNotThrow(properties::validate);
	}

	@Test
	void rejectsIncompleteCredentials() {
		CatalogImageStorageProperties properties = validProperties();
		properties.getS3().setAccessKey("test");

		assertThrows(IllegalStateException.class, properties::validate);
	}

	private static CatalogImageStorageProperties validProperties() {
		CatalogImageStorageProperties properties = new CatalogImageStorageProperties();
		properties.setPublicBaseUrl("http://localhost:8080/api/v1/catalog/image-content");
		properties.getS3().setRegion("us-east-1");
		properties.getS3().setBucket("spacefit-local-images");
		return properties;
	}
}
