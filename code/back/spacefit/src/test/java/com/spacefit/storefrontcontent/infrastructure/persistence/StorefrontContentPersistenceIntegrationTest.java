package com.spacefit.storefrontcontent.infrastructure.persistence;

import com.spacefit.storefrontcontent.application.ContentVersionConflictException;
import com.spacefit.storefrontcontent.domain.ContentLink;
import com.spacefit.storefrontcontent.domain.FocalPoint;
import com.spacefit.storefrontcontent.domain.hero.HeroBanner;
import com.spacefit.storefrontcontent.domain.home.HomePageConfiguration;
import com.spacefit.storefrontcontent.domain.media.StorefrontMedia;
import com.spacefit.storefrontcontent.domain.musafit.MusaFitFeature;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers(disabledWithoutDocker = true)
@DataJpaTest(properties = {
		"spring.flyway.locations=classpath:db/migration/identity,classpath:db/migration/customer,classpath:db/migration/catalog,classpath:db/migration/cart,classpath:db/migration/messaging,classpath:db/migration/storefront-content,classpath:db/migration/payment,classpath:db/migration/order",
		"spring.jpa.hibernate.ddl-auto=validate",
		"spring.jpa.properties.hibernate.generate_statistics=true"
})
/** Documenta os cenários automatizados de {@code StorefrontContentPersistenceIntegrationTest}. */
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class StorefrontContentPersistenceIntegrationTest {

	@Container
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
			.withDatabaseName("spacefit_storefront_content_test")
			.withUsername("spacefit").withPassword("spacefit_test");

	/** Verifica o comportamento descrito pelo cenário {@code databaseProperties}. */
	@DynamicPropertySource
	static void databaseProperties(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
		registry.add("spring.datasource.username", POSTGRES::getUsername);
		registry.add("spring.datasource.password", POSTGRES::getPassword);
	}

	@Autowired SpringDataHomeRepository springHomes;
	@Autowired SpringDataHomeSectionRepository springSections;
	@Autowired SpringDataHeroRepository springHeroes;
	@Autowired SpringDataMusaFitRepository springMusa;
	@Autowired SpringDataStorefrontMediaRepository springMedia;
	@Autowired JdbcTemplate jdbc;
	@Autowired EntityManagerFactory entityManagerFactory;

	/** Verifica o comportamento descrito pelo cenário {@code createsValidatedSchemaAndOnlyTheStructuralHomeSeed}. */
	@Test
	void createsValidatedSchemaAndOnlyTheStructuralHomeSeed() {
		List<String> tables = jdbc.queryForList("""
				select table_name from information_schema.tables
				where table_schema = 'storefront_content'
				""", String.class);
		assertEquals(Set.of("home_page_configuration", "home_section", "storefront_media",
				"hero_banner", "musa_fit_feature", "featured_category_slot"), Set.copyOf(tables));
		assertEquals(1, jdbc.queryForObject("""
				select count(*) from public.flyway_schema_history
				where success = true and description like 'storefront content %'
				""", Integer.class));
		assertEquals(4, jdbc.queryForObject("select count(*) from storefront_content.home_section", Integer.class));
		assertEquals(0, jdbc.queryForObject("select count(*) from storefront_content.hero_banner", Integer.class));
	}

	/** Verifica o comportamento descrito pelo cenário {@code persistsVersionedContentAndLoadsPublicationQueriesWithoutNPlusOne}. */
	@Test
	void persistsVersionedContentAndLoadsPublicationQueriesWithoutNPlusOne() {
		Instant now = Instant.now();
		UUID actor = UUID.randomUUID();
		UUID mediaId = UUID.randomUUID();
		StorefrontMediaRepositoryAdapter media = new StorefrontMediaRepositoryAdapter(springMedia);
		media.save(StorefrontMedia.create(mediaId, UUID.randomUUID() + ".png", "hero.png",
				"image/png", 10, 100, 80, "a".repeat(64), now, actor));

		HeroBannerRepositoryAdapter heroes = new HeroBannerRepositoryAdapter(springHeroes);
		HeroBanner hero = heroes.save(HeroBanner.create(UUID.randomUUID(), "Principal", null,
				"Treine melhor", null, mediaId, null, "Atleta", false, FocalPoint.centered(),
				ContentLink.none(), 1, actor, now));
		hero.publish(null, null, actor, now.plusSeconds(1));
		HeroBanner published = heroes.save(hero);
		assertEquals(1, published.version());

		MusaFitFeatureRepositoryAdapter musa = new MusaFitFeatureRepositoryAdapter(springMusa);
		MusaFitFeature feature = musa.save(MusaFitFeature.create(UUID.randomUUID(), "Musa 1",
				"Ana", null, null, mediaId, null, "Ana treinando", false,
				FocalPoint.centered(), ContentLink.none(), 0, actor, now));
		feature.publish(null, null, actor, now.plusSeconds(1));
		musa.save(feature);
		assertTrue(media.isPubliclyReferenced(mediaId, now.plusSeconds(2)));
		assertFalse(media.isPubliclyReferenced(UUID.randomUUID(), now.plusSeconds(2)));

		SessionFactory sessions = entityManagerFactory.unwrap(SessionFactory.class);
		sessions.getStatistics().clear();
		assertEquals(1, heroes.findEffectiveAt(now.plusSeconds(2)).size());
		assertEquals(1, musa.findEffectiveAt(now.plusSeconds(2), 12).size());
		assertEquals(2, sessions.getStatistics().getPrepareStatementCount());
	}

	/** Verifica o comportamento descrito pelo cenário {@code reordersHomeAndMusaInTwoPhasesUnderSetLocks}. */
	@Test
	void reordersHomeAndMusaInTwoPhasesUnderSetLocks() {
		HomePageConfigurationRepositoryAdapter homes = new HomePageConfigurationRepositoryAdapter(springHomes, springSections);
		HomePageConfiguration home = homes.findCurrentForUpdate().orElseThrow();
		List<UUID> reversedSections = new ArrayList<>(home.sections().stream().map(section -> section.id()).toList());
		Collections.reverse(reversedSections);
		home.reorderSections(reversedSections, UUID.randomUUID(), Instant.now().plusSeconds(2));
		HomePageConfiguration savedHome = homes.save(home);
		assertEquals(reversedSections, savedHome.sections().stream().map(section -> section.id()).toList());

		UUID actor = UUID.randomUUID();
		Instant now = Instant.now();
		UUID mediaId = UUID.randomUUID();
		new StorefrontMediaRepositoryAdapter(springMedia).save(StorefrontMedia.create(mediaId,
				UUID.randomUUID() + ".jpg", "musa.jpg", "image/jpeg", 10, 40, 40,
				"b".repeat(64), now, actor));
		MusaFitFeatureRepositoryAdapter musa = new MusaFitFeatureRepositoryAdapter(springMusa);
		MusaFitFeature first = musa.save(feature(mediaId, 0, actor, now));
		MusaFitFeature second = musa.save(feature(mediaId, 1, actor, now));
		first.reorder(1, actor, now.plusSeconds(1));
		second.reorder(0, actor, now.plusSeconds(1));
		List<MusaFitFeature> reordered = musa.reorderInTwoPhases(List.of(first, second));
		assertEquals(List.of(0, 1), reordered.stream().map(MusaFitFeature::position).sorted().toList());
	}

	/** Verifica o comportamento descrito pelo cenário {@code translatesJpaOptimisticLockFailureToApplicationConflict}. */
	@Test
	void translatesJpaOptimisticLockFailureToApplicationConflict() {
		Instant now = Instant.now();
		UUID actor = UUID.randomUUID();
		UUID mediaId = UUID.randomUUID();
		new StorefrontMediaRepositoryAdapter(springMedia).save(StorefrontMedia.create(mediaId,
				UUID.randomUUID() + ".png", "hero.png", "image/png", 10, 10, 10,
				"c".repeat(64), now, actor));
		HeroBannerRepositoryAdapter heroes = new HeroBannerRepositoryAdapter(springHeroes);
		HeroBanner stale = heroes.save(HeroBanner.create(UUID.randomUUID(), "Hero", null, "Title",
				null, mediaId, null, "Alt", false, FocalPoint.centered(), ContentLink.none(),
				0, actor, now));
		jdbc.update("update storefront_content.hero_banner set version = version + 1 where id = ?", stale.id());
		stale.update("Hero 2", null, "Title", null, mediaId, null, "Alt", false,
				FocalPoint.centered(), ContentLink.none(), 0, actor, now.plusSeconds(1));
		assertThrows(ContentVersionConflictException.class, () -> heroes.save(stale));
	}

	/** Verifica o comportamento descrito pelo cenário {@code feature}. */
	private static MusaFitFeature feature(UUID mediaId, int position, UUID actor, Instant now) {
		return MusaFitFeature.create(UUID.randomUUID(), "Musa " + position, "Nome " + position,
				null, null, mediaId, null, "Alt", false, FocalPoint.centered(),
				ContentLink.none(), position, actor, now);
	}
}
