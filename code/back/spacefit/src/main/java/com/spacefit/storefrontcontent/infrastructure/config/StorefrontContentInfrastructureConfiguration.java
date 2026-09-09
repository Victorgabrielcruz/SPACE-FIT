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

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties({StorefrontContentProperties.class, StorefrontMediaStorageProperties.class})
public class StorefrontContentInfrastructureConfiguration {

	@Bean StorefrontContentIdGenerator storefrontContentIdGenerator() { return UUID::randomUUID; }
	@Bean AfterCommitExecutor storefrontAfterCommitExecutor() { return new SpringAfterCommitExecutor(); }
	@Bean
	StorefrontContentEventPublisher storefrontContentEventPublisher(ApplicationEventPublisher events) {
		return new SpringStorefrontContentEventPublisher(events);
	}
	@Bean
	StorefrontHomeCacheInvalidationListener storefrontHomeCacheInvalidationListener(StorefrontHomeCache cache) {
		return new StorefrontHomeCacheInvalidationListener(cache);
	}
	@Bean
	StorefrontProductRemovalService storefrontProductRemovalService(HeroBannerRepository heroes,
			MusaFitFeatureRepository musaFit, FeaturedCategorySlotRepository featured,
			StorefrontHomeCache cache) {
		return new StorefrontProductRemovalService(heroes, musaFit, featured, cache);
	}
	@Bean
	CatalogProductDeletedListener catalogProductDeletedListener(StorefrontProductRemovalService removals) {
		return new CatalogProductDeletedListener(removals);
	}
	@Bean
	CatalogCategoryDeletedListener catalogCategoryDeletedListener(StorefrontProductRemovalService removals) {
		return new CatalogCategoryDeletedListener(removals);
	}
	@Bean
	CatalogCategoriesChangedListener catalogCategoriesChangedListener(StorefrontHomeCache cache) {
		return new CatalogCategoriesChangedListener(cache);
	}

	@Bean
	StorefrontTechnicalContext storefrontTechnicalContext(CurrentActor actors, AuditApi audit,
			CorrelationContext correlations) {
		return new SpringStorefrontTechnicalContext(actors, audit, correlations);
	}

	@Bean
	@ConditionalOnMissingBean(MeterRegistry.class)
	MeterRegistry storefrontMeterRegistry() { return new SimpleMeterRegistry(); }

	@Bean
	StorefrontContentMetrics storefrontContentMetrics(MeterRegistry registry) {
		return new StorefrontContentMetrics(registry);
	}

	@Bean
	StorefrontHomeCache storefrontHomeCache(ObjectMapper objectMapper, Clock clock,
			StorefrontContentProperties properties, StorefrontContentMetrics metrics) {
		properties.validate();
		return new InMemoryStorefrontHomeCache(objectMapper, clock, properties.getHomeCacheTtl(), metrics);
	}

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

	@Bean
	StorefrontMediaStorage storefrontMediaStorage(
			@Qualifier("storefrontMediaS3Client") S3Client s3,
			StorefrontMediaStorageProperties properties, StorefrontContentMetrics metrics) {
		return new S3StorefrontMediaStorage(s3, properties.getS3().getBucket(),
				properties.getMaximumSize().toBytes(), properties.getMaximumWidth(),
				properties.getMaximumHeight(), metrics);
	}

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

	@Bean
	HeroApplicationService heroApplicationService(HeroBannerRepository heroes,
			StorefrontMediaRepository media, CatalogStorefrontApi catalog,
			StorefrontContentIdGenerator ids, StorefrontTechnicalContext technicalContext,
			StorefrontContentEventPublisher events, Clock clock) {
		return new HeroApplicationService(heroes, media, catalog, ids, technicalContext, events, clock);
	}

	@Bean
	MusaFitApplicationService musaFitApplicationService(MusaFitFeatureRepository features,
			StorefrontMediaRepository media, CatalogStorefrontApi catalog,
			StorefrontContentIdGenerator ids, StorefrontTechnicalContext technicalContext,
			StorefrontContentEventPublisher events, Clock clock) {
		return new MusaFitApplicationService(features, media, catalog, ids, technicalContext, events, clock);
	}

	@Bean
	StorefrontMediaApplicationService storefrontMediaApplicationService(
			StorefrontMediaRepository media, StorefrontMediaStorage storage,
			StorefrontContentIdGenerator ids, StorefrontTechnicalContext technicalContext,
			AfterCommitExecutor afterCommit, Clock clock) {
		return new StorefrontMediaApplicationService(media, storage, ids, technicalContext, afterCommit, clock);
	}

	private static boolean blank(String value) { return value == null || value.isBlank(); }
}
