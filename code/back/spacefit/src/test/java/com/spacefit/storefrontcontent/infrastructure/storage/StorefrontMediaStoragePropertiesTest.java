package com.spacefit.storefrontcontent.infrastructure.storage;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StorefrontMediaStoragePropertiesTest {
	@Test
	void validatesPrivateS3ConfigurationAndCredentialPairs() {
		StorefrontMediaStorageProperties properties = valid();
		assertDoesNotThrow(properties::validate);
		properties.getS3().setAccessKey("test");
		assertThrows(IllegalStateException.class, properties::validate);
		properties.getS3().setSecretKey("test");
		assertDoesNotThrow(properties::validate);
	}

	private static StorefrontMediaStorageProperties valid() {
		StorefrontMediaStorageProperties properties = new StorefrontMediaStorageProperties();
		properties.getS3().setRegion("us-east-1");
		properties.getS3().setBucket("private-storefront-media");
		return properties;
	}
}
