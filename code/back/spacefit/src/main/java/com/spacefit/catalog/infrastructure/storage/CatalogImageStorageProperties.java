package com.spacefit.catalog.infrastructure.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;

@ConfigurationProperties("spacefit.catalog.images")
public class CatalogImageStorageProperties {

	private String publicBaseUrl;
	private DataSize maximumSize = DataSize.ofMegabytes(5);
	private final S3 s3 = new S3();

	public String getPublicBaseUrl() { return publicBaseUrl; }
	public void setPublicBaseUrl(String publicBaseUrl) { this.publicBaseUrl = publicBaseUrl; }
	public DataSize getMaximumSize() { return maximumSize; }
	public void setMaximumSize(DataSize maximumSize) { this.maximumSize = maximumSize; }
	public S3 getS3() { return s3; }

	public void validate() {
		if (blank(publicBaseUrl) || maximumSize == null || maximumSize.toBytes() < 1) {
			throw new IllegalStateException("Catalog image public-base-url and a positive maximum-size are required");
		}
		if (blank(s3.region) || blank(s3.bucket)) {
			throw new IllegalStateException("Catalog image S3 region and bucket are required");
		}
		if (blank(s3.accessKey) != blank(s3.secretKey)) {
			throw new IllegalStateException("Catalog image S3 access-key and secret-key must be configured together");
		}
	}

	private static boolean blank(String value) {
		return value == null || value.isBlank();
	}

	public static class S3 {
		private String region;
		private String bucket;
		private String endpoint;
		private String accessKey;
		private String secretKey;

		public String getRegion() { return region; }
		public void setRegion(String region) { this.region = region; }
		public String getBucket() { return bucket; }
		public void setBucket(String bucket) { this.bucket = bucket; }
		public String getEndpoint() { return endpoint; }
		public void setEndpoint(String endpoint) { this.endpoint = endpoint; }
		public String getAccessKey() { return accessKey; }
		public void setAccessKey(String accessKey) { this.accessKey = accessKey; }
		public String getSecretKey() { return secretKey; }
		public void setSecretKey(String secretKey) { this.secretKey = secretKey; }
	}
}
