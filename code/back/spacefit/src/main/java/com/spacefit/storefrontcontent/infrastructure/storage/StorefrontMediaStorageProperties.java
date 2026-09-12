package com.spacefit.storefrontcontent.infrastructure.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;

/** Agrupa propriedades externas tipadas e validadas para {@code StorefrontMediaStorageProperties}. */
@ConfigurationProperties("spacefit.storefront-content.media")
public class StorefrontMediaStorageProperties {

	private DataSize maximumSize = DataSize.ofMegabytes(8);
	private int maximumWidth = 4096;
	private int maximumHeight = 4096;
	private final S3 s3 = new S3();

	/** Retorna a propriedade configurada correspondente. */
	public DataSize getMaximumSize() { return maximumSize; }
	/** Define a propriedade externa correspondente durante o binding de configuração. */
	public void setMaximumSize(DataSize maximumSize) { this.maximumSize = maximumSize; }
	/** Retorna a propriedade configurada correspondente. */
	public int getMaximumWidth() { return maximumWidth; }
	/** Define a propriedade externa correspondente durante o binding de configuração. */
	public void setMaximumWidth(int maximumWidth) { this.maximumWidth = maximumWidth; }
	/** Retorna a propriedade configurada correspondente. */
	public int getMaximumHeight() { return maximumHeight; }
	/** Define a propriedade externa correspondente durante o binding de configuração. */
	public void setMaximumHeight(int maximumHeight) { this.maximumHeight = maximumHeight; }
	/** Retorna a propriedade configurada correspondente. */
	public S3 getS3() { return s3; }

	/** Valida a coerência e a presença das propriedades obrigatórias. */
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

	/** Indica se o valor textual está ausente ou vazio. */
	private static boolean blank(String value) { return value == null || value.isBlank(); }

	/** Agrupa propriedades externas tipadas e validadas para {@code S3}. */
	public static class S3 {
		private String region;
		private String bucket;
		private String endpoint;
		private String accessKey;
		private String secretKey;

		/** Retorna a propriedade configurada correspondente. */
		public String getRegion() { return region; }
		/** Define a propriedade externa correspondente durante o binding de configuração. */
		public void setRegion(String region) { this.region = region; }
		/** Retorna a propriedade configurada correspondente. */
		public String getBucket() { return bucket; }
		/** Define a propriedade externa correspondente durante o binding de configuração. */
		public void setBucket(String bucket) { this.bucket = bucket; }
		/** Retorna a propriedade configurada correspondente. */
		public String getEndpoint() { return endpoint; }
		/** Define a propriedade externa correspondente durante o binding de configuração. */
		public void setEndpoint(String endpoint) { this.endpoint = endpoint; }
		/** Retorna a propriedade configurada correspondente. */
		public String getAccessKey() { return accessKey; }
		/** Define a propriedade externa correspondente durante o binding de configuração. */
		public void setAccessKey(String accessKey) { this.accessKey = accessKey; }
		/** Retorna a propriedade configurada correspondente. */
		public String getSecretKey() { return secretKey; }
		/** Define a propriedade externa correspondente durante o binding de configuração. */
		public void setSecretKey(String secretKey) { this.secretKey = secretKey; }
	}
}
