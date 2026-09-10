package com.spacefit.catalog.infrastructure.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;

/**
 * Propriedades de configuração do armazenamento de imagens do catálogo, vinculadas
 * ao prefixo {@code spacefit.catalog.images}, incluindo a URL pública base, o
 * tamanho máximo permitido por imagem e as configurações de acesso ao bucket S3
 * (região, bucket, endpoint e credenciais).
 */
@ConfigurationProperties("spacefit.catalog.images")
public class CatalogImageStorageProperties {

	private String publicBaseUrl;
	private DataSize maximumSize = DataSize.ofMegabytes(5);
	private final S3 s3 = new S3();

	/** @return URL base usada para expor publicamente as imagens armazenadas */
	public String getPublicBaseUrl() { return publicBaseUrl; }
	/** @param publicBaseUrl URL base usada para expor publicamente as imagens armazenadas */
	public void setPublicBaseUrl(String publicBaseUrl) { this.publicBaseUrl = publicBaseUrl; }
	/** @return tamanho máximo aceito para cada imagem */
	public DataSize getMaximumSize() { return maximumSize; }
	/** @param maximumSize tamanho máximo aceito para cada imagem */
	public void setMaximumSize(DataSize maximumSize) { this.maximumSize = maximumSize; }
	/** @return propriedades de conexão com o armazenamento compatível com S3 */
	public S3 getS3() { return s3; }

	/**
	 * Valida se as propriedades obrigatórias de armazenamento de imagens foram
	 * configuradas corretamente (URL pública base, tamanho máximo positivo,
	 * região e bucket S3, e credenciais completas quando informadas).
	 *
	 * @throws IllegalStateException se alguma propriedade obrigatória estiver ausente ou inválida
	 */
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

	/**
	 * Verifica se um valor de configuração está ausente ou contém apenas espaços.
	 *
	 * @param value valor a verificar
	 * @return {@code true} quando o valor não foi efetivamente informado
	 */
	private static boolean blank(String value) {
		return value == null || value.isBlank();
	}

	/**
	 * Configurações de acesso ao bucket S3 (ou serviço compatível com S3) usado para
	 * armazenar as imagens do catálogo.
	 */
	public static class S3 {
		private String region;
		private String bucket;
		private String endpoint;
		private String accessKey;
		private String secretKey;

		/** @return região do bucket */
		public String getRegion() { return region; }
		/** @param region região do bucket */
		public void setRegion(String region) { this.region = region; }
		/** @return nome do bucket */
		public String getBucket() { return bucket; }
		/** @param bucket nome do bucket */
		public void setBucket(String bucket) { this.bucket = bucket; }
		/** @return endpoint customizado, ou {@code null} para usar o endpoint padrão */
		public String getEndpoint() { return endpoint; }
		/** @param endpoint endpoint customizado do serviço compatível com S3 */
		public void setEndpoint(String endpoint) { this.endpoint = endpoint; }
		/** @return chave de acesso configurada, ou {@code null} para a cadeia padrão de credenciais */
		public String getAccessKey() { return accessKey; }
		/** @param accessKey chave de acesso ao serviço de armazenamento */
		public void setAccessKey(String accessKey) { this.accessKey = accessKey; }
		/** @return chave secreta configurada, ou {@code null} para a cadeia padrão de credenciais */
		public String getSecretKey() { return secretKey; }
		/** @param secretKey chave secreta do serviço de armazenamento */
		public void setSecretKey(String secretKey) { this.secretKey = secretKey; }
	}
}
