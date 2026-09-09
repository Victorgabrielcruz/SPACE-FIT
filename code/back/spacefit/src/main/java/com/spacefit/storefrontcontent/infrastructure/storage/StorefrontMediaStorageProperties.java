package com.spacefit.storefrontcontent.infrastructure.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;

@ConfigurationProperties("spacefit.storefront-content.media")
public class StorefrontMediaStorageProperties {

	private DataSize maximumSize = DataSize.ofMegabytes(8);
	private int maximumWidth = 4096;
	private int maximumHeight = 4096;
	private final S3 s3 = new S3();

	public DataSize getMaximumSize() { return maximumSize; }
	public void setMaximumSize(DataSize maximumSize) { this.maximumSize = maximumSize; }
	public int getMaximumWidth() { return maximumWidth; }
	public void setMaximumWidth(int maximumWidth) { this.maximumWidth = maximumWidth; }
	public int getMaximumHeight() { return maximumHeight; }
	public void setMaximumHeight(int maximumHeight) { this.maximumHeight = maximumHeight; }
	public S3 getS3() { return s3; }

	public void validate() {
		if (maximumSize == null || maximumSize.toBytes() < 1 || maximumWidth < 1 || maximumHeight < 1) {
			throw new IllegalStateException("Storefront media limits must be positive");
		}
		if (blank(s3.region) || blank(s3.bucket)) {
			throw new IllegalStateException("Storefront media S3 region and bucket are required");
		}
		if (blank(s3.accessKey) != blank(s3.secretKey)) {
			throw new IllegalStateException("Storefront media S3 access-key and secret-key must be configured together");
		}
	}

	private static boolean blank(String value) { return value == null || value.isBlank(); }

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
