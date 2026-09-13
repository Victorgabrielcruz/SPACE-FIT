package com.spacefit.storefrontcontent.infrastructure.config;

import tools.jackson.databind.ObjectMapper;
import com.spacefit.catalog.CatalogStorefrontApi;
import com.spacefit.shared.AuditApi;
import com.spacefit.shared.CorrelationContext;
import com.spacefit.shared.CurrentActor;
import com.spacefit.storefrontcontent.application.HeroApplicationService;
import com.spacefit.storefrontcontent.application.MusaFitApplicationService;
import com.spacefit.storefrontcontent.application.StorefrontHomeApplicationService;
import com.spacefit.storefrontcontent.application.StorefrontMediaApplicationService;
import com.spacefit.storefrontcontent.application.StorefrontProductRemovalService;
import com.spacefit.storefrontcontent.application.port.AfterCommitExecutor;
import com.spacefit.storefrontcontent.application.port.FeaturedCategorySlotRepository;
import com.spacefit.storefrontcontent.application.port.HeroBannerRepository;
import com.spacefit.storefrontcontent.application.port.HomePageConfigurationRepository;
import com.spacefit.storefrontcontent.application.port.MusaFitFeatureRepository;
import com.spacefit.storefrontcontent.application.port.StorefrontContentIdGenerator;
import com.spacefit.storefrontcontent.application.port.StorefrontContentEventPublisher;
import com.spacefit.storefrontcontent.application.port.StorefrontContentObservability;
import com.spacefit.storefrontcontent.application.port.StorefrontHomeCache;
import com.spacefit.storefrontcontent.application.port.StorefrontMediaRepository;
import com.spacefit.storefrontcontent.application.port.StorefrontMediaStorage;
import com.spacefit.storefrontcontent.application.port.StorefrontTechnicalContext;
import com.spacefit.storefrontcontent.infrastructure.cache.InMemoryStorefrontHomeCache;
import com.spacefit.storefrontcontent.infrastructure.integration.SpringStorefrontTechnicalContext;
import com.spacefit.storefrontcontent.infrastructure.event.SpringStorefrontContentEventPublisher;
import com.spacefit.storefrontcontent.infrastructure.event.StorefrontHomeCacheInvalidationListener;
import com.spacefit.storefrontcontent.infrastructure.event.CatalogProductDeletedListener;
import com.spacefit.storefrontcontent.infrastructure.event.CatalogCategoryDeletedListener;
import com.spacefit.storefrontcontent.infrastructure.event.CatalogCategoriesChangedListener;
import com.spacefit.storefrontcontent.infrastructure.observability.StorefrontContentMetrics;
import com.spacefit.storefrontcontent.infrastructure.storage.S3StorefrontMediaStorage;
import com.spacefit.storefrontcontent.infrastructure.storage.StorefrontMediaStorageProperties;
import com.spacefit.storefrontcontent.infrastructure.transaction.SpringAfterCommitExecutor;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.ApplicationEventPublisher;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;

import java.net.URI;
import java.time.Clock;
import java.util.UUID;

/** Declara e conecta os adapters de infraestrutura usados pelo módulo de conteúdo da vitrine. */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties({StorefrontContentProperties.class, StorefrontMediaStorageProperties.class})
public class StorefrontContentInfrastructureConfiguration {

	/** Cria o gerador padrão de UUIDs usado pelas entidades do módulo. */
	@Bean StorefrontContentIdGenerator storefrontContentIdGenerator() { return UUID::randomUUID; }
	/** Cria o executor de efeitos colaterais posteriores ao commit. */
	@Bean AfterCommitExecutor storefrontAfterCommitExecutor() { return new SpringAfterCommitExecutor(); }
	/** Cria o publicador Spring dos eventos internos de alteração da home. */
	@Bean
	StorefrontContentEventPublisher storefrontContentEventPublisher(ApplicationEventPublisher events) {
		return new SpringStorefrontContentEventPublisher(events);
	}
	/** Cria o listener que invalida o cache depois que a transação de conteúdo confirma. */
	@Bean
	StorefrontHomeCacheInvalidationListener storefrontHomeCacheInvalidationListener(StorefrontHomeCache cache) {
		return new StorefrontHomeCacheInvalidationListener(cache);
	}
	/** Cria o serviço que remove referências editoriais a itens excluídos do catálogo. */
	@Bean
	StorefrontProductRemovalService storefrontProductRemovalService(HeroBannerRepository heroes,
			MusaFitFeatureRepository musaFit, FeaturedCategorySlotRepository featured,
			StorefrontHomeCache cache) {
		return new StorefrontProductRemovalService(heroes, musaFit, featured, cache);
	}
	/** Cria o consumidor do evento de exclusão de produto do catálogo. */
	@Bean
	CatalogProductDeletedListener catalogProductDeletedListener(StorefrontProductRemovalService removals) {
		return new CatalogProductDeletedListener(removals);
	}
	/** Cria o consumidor do evento de exclusão de categoria do catálogo. */
	@Bean
	CatalogCategoryDeletedListener catalogCategoryDeletedListener(StorefrontProductRemovalService removals) {
		return new CatalogCategoryDeletedListener(removals);
	}
	/** Cria o consumidor que invalida a home quando dados públicos de categorias mudam. */
	@Bean
	CatalogCategoriesChangedListener catalogCategoriesChangedListener(StorefrontHomeCache cache) {
		return new CatalogCategoriesChangedListener(cache);
	}

	/** Adapta ator, auditoria e correlação compartilhados ao contrato do módulo. */
	@Bean
	StorefrontTechnicalContext storefrontTechnicalContext(CurrentActor actors, AuditApi audit,
			CorrelationContext correlations) {
		return new SpringStorefrontTechnicalContext(actors, audit, correlations);
	}

	/** Fornece um registry mínimo quando a aplicação não configurou Micrometer. */
	@Bean
	@ConditionalOnMissingBean(MeterRegistry.class)
	MeterRegistry storefrontMeterRegistry() { return new SimpleMeterRegistry(); }

	/** Cria o coletor de métricas específico de Storefront Content. */
	@Bean
	StorefrontContentMetrics storefrontContentMetrics(MeterRegistry registry) {
		return new StorefrontContentMetrics(registry);
	}

	/** Cria o cache em memória com serialização, relógio e TTL configuráveis. */
	@Bean
	StorefrontHomeCache storefrontHomeCache(ObjectMapper objectMapper, Clock clock,
			StorefrontContentProperties properties, StorefrontContentMetrics metrics) {
		properties.validate();
		return new InMemoryStorefrontHomeCache(objectMapper, clock, properties.getHomeCacheTtl(), metrics);
	}

	/** Cria e expõe o bean de {@code storefrontMediaS3Client} usado pela composição do módulo. */
	@Bean(name = "storefrontMediaS3Client", destroyMethod = "close")
	S3Client storefrontMediaS3Client(StorefrontMediaStorageProperties properties) {
		properties.validate();
		StorefrontMediaStorageProperties.S3 settings = properties.getS3();
		S3ClientBuilder builder = S3Client.builder().region(Region.of(settings.getRegion()));
		if (!blank(settings.getEndpoint())) builder.endpointOverride(URI.create(settings.getEndpoint())).forcePathStyle(true);
		if (!blank(settings.getAccessKey())) builder.credentialsProvider(StaticCredentialsProvider.create(
				AwsBasicCredentials.create(settings.getAccessKey(), settings.getSecretKey())));
		return builder.build();
	}

	/** Cria e expõe o bean de {@code storefrontMediaStorage} usado pela composição do módulo. */
	@Bean
	StorefrontMediaStorage storefrontMediaStorage(
			@Qualifier("storefrontMediaS3Client") S3Client s3,
			StorefrontMediaStorageProperties properties, StorefrontContentMetrics metrics) {
		return new S3StorefrontMediaStorage(s3, properties.getS3().getBucket(),
				properties.getMaximumSize().toBytes(), properties.getMaximumWidth(),
				properties.getMaximumHeight(), metrics);
	}

	/** Cria e expõe o bean de {@code storefrontHomeApplicationService} usado pela composição do módulo. */
	@Bean
	StorefrontHomeApplicationService storefrontHomeApplicationService(
			HomePageConfigurationRepository homes, HeroBannerRepository heroes,
			MusaFitFeatureRepository musaFit, FeaturedCategorySlotRepository featured,
			CatalogStorefrontApi catalog, StorefrontContentIdGenerator ids,
			StorefrontTechnicalContext technicalContext, StorefrontHomeCache cache,
			StorefrontContentEventPublisher events, Clock clock,
			StorefrontContentObservability observability) {
		return new StorefrontHomeApplicationService(homes, heroes, musaFit, featured, catalog,
				ids, technicalContext, cache, events, clock, observability);
	}

	/** Executa a operação técnica {@code heroApplicationService} conforme o contrato do adapter. */
	@Bean
	HeroApplicationService heroApplicationService(HeroBannerRepository heroes,
			StorefrontMediaRepository media, CatalogStorefrontApi catalog,
			StorefrontContentIdGenerator ids, StorefrontTechnicalContext technicalContext,
			StorefrontContentEventPublisher events, Clock clock) {
		return new HeroApplicationService(heroes, media, catalog, ids, technicalContext, events, clock);
	}

	/** Executa a operação técnica {@code musaFitApplicationService} conforme o contrato do adapter. */
	@Bean
	MusaFitApplicationService musaFitApplicationService(MusaFitFeatureRepository features,
			StorefrontMediaRepository media, CatalogStorefrontApi catalog,
			StorefrontContentIdGenerator ids, StorefrontTechnicalContext technicalContext,
			StorefrontContentEventPublisher events, Clock clock) {
		return new MusaFitApplicationService(features, media, catalog, ids, technicalContext, events, clock);
	}

	/** Cria e expõe o bean de {@code storefrontMediaApplicationService} usado pela composição do módulo. */
	@Bean
	StorefrontMediaApplicationService storefrontMediaApplicationService(
			StorefrontMediaRepository media, StorefrontMediaStorage storage,
			StorefrontContentIdGenerator ids, StorefrontTechnicalContext technicalContext,
			AfterCommitExecutor afterCommit, Clock clock) {
		return new StorefrontMediaApplicationService(media, storage, ids, technicalContext, afterCommit, clock);
	}

	/** Indica se o valor textual está ausente ou vazio. */
	private static boolean blank(String value) { return value == null || value.isBlank(); }
}
