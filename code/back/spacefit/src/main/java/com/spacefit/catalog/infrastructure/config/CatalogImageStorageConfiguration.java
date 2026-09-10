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

/**
 * Configuração Spring responsável por registrar os beans necessários ao armazenamento
 * de imagens do catálogo (produtos e categorias) em um serviço compatível com S3.
 *
 * <p>Registra o cliente {@link S3Client}, o adapter {@link CatalogImageStorage} apoiado
 * em {@link S3CatalogImageStorage} e os serviços de upload de imagem de produto e de
 * categoria, todos configurados a partir de {@link CatalogImageStorageProperties}.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(CatalogImageStorageProperties.class)
public class CatalogImageStorageConfiguration {

	/**
	 * Cria o cliente S3 usado para armazenar e recuperar imagens do catálogo, aplicando
	 * região, endpoint customizado (quando informado) e credenciais estáticas (quando
	 * informadas) a partir das propriedades de configuração.
	 *
	 * @param properties propriedades de configuração de armazenamento de imagens do catálogo
	 * @return cliente S3 configurado, fechado automaticamente no encerramento do contexto
	 * @throws IllegalStateException se as propriedades obrigatórias forem inválidas
	 */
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

	/**
	 * Cria o adapter de armazenamento de imagens do catálogo que implementa o port
	 * {@link CatalogImageStorage} usando o cliente S3 e o bucket configurado.
	 *
	 * @param catalogImageS3Client cliente S3 usado para as operações de armazenamento
	 * @param properties propriedades de configuração de armazenamento de imagens do catálogo
	 * @return implementação de {@link CatalogImageStorage} apoiada em S3
	 */
	@Bean
	CatalogImageStorage catalogImageStorage(S3Client catalogImageS3Client,
			CatalogImageStorageProperties properties) {
		return new S3CatalogImageStorage(catalogImageS3Client, properties.getS3().getBucket(),
				properties.getPublicBaseUrl());
	}

	/**
	 * Cria o serviço responsável por processar o upload de imagens de produto,
	 * aplicando o limite de tamanho máximo configurado.
	 *
	 * @param products serviço de aplicação de produtos
	 * @param storage adapter de armazenamento de imagens do catálogo
	 * @param properties propriedades de configuração de armazenamento de imagens do catálogo
	 * @return serviço de upload de imagem de produto
	 */
	@Bean
	ProductImageUploadService productImageUploadService(ProductApplicationService products,
			CatalogImageStorage storage, CatalogImageStorageProperties properties) {
		return new ProductImageUploadService(products, storage, properties.getMaximumSize().toBytes());
	}

	/**
	 * Cria o serviço responsável por processar o upload de imagens de categoria,
	 * aplicando o limite de tamanho máximo configurado.
	 *
	 * @param categories serviço de aplicação de categorias
	 * @param storage adapter de armazenamento de imagens do catálogo
	 * @param properties propriedades de configuração de armazenamento de imagens do catálogo
	 * @return serviço de upload de imagem de categoria
	 */
	@Bean
	CategoryImageUploadService categoryImageUploadService(CategoryApplicationService categories,
			CatalogImageStorage storage, CatalogImageStorageProperties properties) {
		return new CategoryImageUploadService(categories, storage, properties.getMaximumSize().toBytes());
	}

	/**
	 * Verifica se uma propriedade textual opcional não foi informada.
	 *
	 * @param value valor de configuração a verificar
	 * @return {@code true} para valor nulo, vazio ou composto apenas por espaços
	 */
	private static boolean blank(String value) {
		return value == null || value.isBlank();
	}
}
