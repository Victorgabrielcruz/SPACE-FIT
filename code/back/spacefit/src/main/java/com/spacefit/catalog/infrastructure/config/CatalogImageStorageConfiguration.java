package com.spacefit.catalog.infrastructure.config;

import com.spacefit.catalog.application.ProductApplicationService;
import com.spacefit.catalog.application.ProductImageUploadService;
import com.spacefit.catalog.application.CategoryApplicationService;
import com.spacefit.catalog.application.CategoryImageUploadService;
import com.spacefit.catalog.application.port.CatalogImageStorage;
import com.spacefit.catalog.infrastructure.storage.CatalogImageStorageProperties;
import com.spacefit.catalog.infrastructure.storage.S3CatalogImageStorage;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;

import java.net.URI;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(CatalogImageStorageProperties.class)
public class CatalogImageStorageConfiguration {

	@Bean(destroyMethod = "close")
	S3Client catalogImageS3Client(CatalogImageStorageProperties properties) {
		properties.validate();
		CatalogImageStorageProperties.S3 settings = properties.getS3();
		S3ClientBuilder builder = S3Client.builder().region(Region.of(settings.getRegion()));
		if (!blank(settings.getEndpoint())) {
			builder.endpointOverride(URI.create(settings.getEndpoint())).forcePathStyle(true);
		}
		if (!blank(settings.getAccessKey())) {
			builder.credentialsProvider(StaticCredentialsProvider.create(
					AwsBasicCredentials.create(settings.getAccessKey(), settings.getSecretKey())));
		}
		return builder.build();
	}

	@Bean
	CatalogImageStorage catalogImageStorage(S3Client catalogImageS3Client,
			CatalogImageStorageProperties properties) {
		return new S3CatalogImageStorage(catalogImageS3Client, properties.getS3().getBucket(),
				properties.getPublicBaseUrl());
	}

	@Bean
	ProductImageUploadService productImageUploadService(ProductApplicationService products,
			CatalogImageStorage storage, CatalogImageStorageProperties properties) {
		return new ProductImageUploadService(products, storage, properties.getMaximumSize().toBytes());
	}

	@Bean
	CategoryImageUploadService categoryImageUploadService(CategoryApplicationService categories,
			CatalogImageStorage storage, CatalogImageStorageProperties properties) {
		return new CategoryImageUploadService(categories, storage, properties.getMaximumSize().toBytes());
	}

	private static boolean blank(String value) {
		return value == null || value.isBlank();
	}
}
