package com.spacefit.storefrontcontent.api;

import com.spacefit.storefrontcontent.api.admin.AdminHeroController;
import com.spacefit.storefrontcontent.api.admin.AdminMusaFitController;
import com.spacefit.storefrontcontent.api.admin.AdminStorefrontHomeController;
import com.spacefit.storefrontcontent.api.admin.AdminStorefrontMediaController;
import com.spacefit.storefrontcontent.api.common.StorefrontContentExceptionHandler;
import com.spacefit.storefrontcontent.application.ContentVersionConflictException;
import com.spacefit.storefrontcontent.application.HeroApplicationService;
import com.spacefit.storefrontcontent.application.MusaFitApplicationService;
import com.spacefit.storefrontcontent.application.StorefrontHomeApplicationService;
import com.spacefit.storefrontcontent.application.StorefrontMediaApplicationService;
import com.spacefit.storefrontcontent.application.model.HomeConfigurationAdminView;
import com.spacefit.storefrontcontent.application.model.HeroAdminView;
import com.spacefit.storefrontcontent.application.model.MusaFitAdminView;
import com.spacefit.storefrontcontent.application.model.StorefrontHomeView;
import com.spacefit.storefrontcontent.application.port.StorefrontHomeCache;
import com.spacefit.storefrontcontent.application.port.StorefrontMediaStorage;
import com.spacefit.storefrontcontent.domain.ContentLink;
import com.spacefit.storefrontcontent.domain.FocalPoint;
import com.spacefit.storefrontcontent.domain.PublicationStatus;
import com.spacefit.storefrontcontent.domain.home.HomeSectionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

/** Documenta os cenários automatizados de {@code StorefrontContentApiTest}. */
@SuppressWarnings("removal")
@SpringJUnitConfig(StorefrontContentApiTest.TestConfiguration.class)
@WebAppConfiguration
class StorefrontContentApiTest {

	private static final Instant NOW = Instant.parse("2026-09-09T03:00:00Z");
	private static final UUID MEDIA_ID = UUID.fromString("4b57e4a8-d8be-4dc4-bbf6-e4ebd5a79a43");
	private final MockMvc mvc;

	/** Inicializa a classe de teste e suas dependências. */
	@Autowired
	StorefrontContentApiTest(WebApplicationContext context) {
		mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
	}

	/** Prepara o estado controlado necessário para os cenários de teste. */
	@BeforeEach
	void reset() {
		clearInvocations(TestConfiguration.HOMES, TestConfiguration.HEROES,
				TestConfiguration.MUSAS, TestConfiguration.MEDIA);
	}

	/** Verifica o comportamento descrito pelo cenário {@code publicHomeReturnsOnlyPublicShapeAndSupportsEtag}. */
	@Test
	void publicHomeReturnsOnlyPublicShapeAndSupportsEtag() throws Exception {
		StorefrontHomeView view = new StorefrontHomeView(NOW, false, List.of(
				new StorefrontHomeView.Section(HomeSectionType.HERO, "Hero", 0,
						new StorefrontHomeView.HeroPayload(new StorefrontHomeView.Hero(
								null, "Treine", null, MEDIA_ID, null, "Atleta", false,
								FocalPoint.centered(), null)))), List.of());
		when(TestConfiguration.HOMES.getPublicStorefrontHomeResource()).thenReturn(
				new StorefrontHomeCache.Entry("\"home-etag\"", view));

		mvc.perform(get("/api/v1/storefront/home"))
				.andExpect(status().isOk()).andExpect(header().string("ETag", "\"home-etag\""))
				.andExpect(jsonPath("$.sections[0].payload.hero.desktopImageUrl")
						.value("/api/v1/storefront-content/media/" + MEDIA_ID + "/content"))
				.andExpect(jsonPath("$.sections[0].payload.hero.desktopMediaId").doesNotExist())
				.andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("internalName"))));

		mvc.perform(get("/api/v1/storefront/home").header("If-None-Match", "\"home-etag\""))
				.andExpect(status().isNotModified());
	}

	/** Verifica o comportamento descrito pelo cenário {@code adminReadAndMutationUseDistinctPermissionsAndCsrf}. */
	@Test
	void adminReadAndMutationUseDistinctPermissionsAndCsrf() throws Exception {
		HomeConfigurationAdminView response = new HomeConfigurationAdminView(MEDIA_ID, 0, NOW, NOW,
				MEDIA_ID, List.of(), List.of());
		when(TestConfiguration.HOMES.getHomeConfiguration()).thenReturn(response);

		mvc.perform(get("/api/v1/admin/storefront-content/home").with(authority("CATALOG_READ")))
				.andExpect(status().isForbidden());
		verifyNoInteractions(TestConfiguration.HOMES);

		mvc.perform(get("/api/v1/admin/storefront-content/home")
				.with(authority("STOREFRONT_CONTENT_READ")))
				.andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"));

		String body = """
				{"expectedVersion":0,"sections":[{"sectionId":"4b57e4a8-d8be-4dc4-bbf6-e4ebd5a79a43",
				"title":"Hero","enabled":true}],"orderedSectionIds":["4b57e4a8-d8be-4dc4-bbf6-e4ebd5a79a43"]}
				""";
		mvc.perform(put("/api/v1/admin/storefront-content/home/sections")
				.with(authority("STOREFRONT_CONTENT_MANAGE"))
				.contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isForbidden());
		mvc.perform(put("/api/v1/admin/storefront-content/home/sections").with(csrf())
				.with(authority("STOREFRONT_CONTENT_MANAGE"))
				.contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isOk());
		verify(TestConfiguration.HOMES).updateHomeSections(any());
	}

	/** Verifica o comportamento descrito pelo cenário {@code adminHeroSerializesDomainLinkAsStableApiContract}. */
	@Test
	void adminHeroSerializesDomainLinkAsStableApiContract() throws Exception {
		UUID productId = UUID.fromString("54274b1e-7d56-4aa8-af68-1db01160a8bd");
		HeroAdminView response = new HeroAdminView(MEDIA_ID, "hero-home", null, "Treine",
				null, MEDIA_ID, null, "Atleta", false, FocalPoint.centered(),
				ContentLink.product(productId, "Comprar"), PublicationStatus.DRAFT,
				null, null, 10, 0, NOW, NOW, MEDIA_ID, MEDIA_ID);
		when(TestConfiguration.HEROES.get(MEDIA_ID)).thenReturn(response);

		mvc.perform(get("/api/v1/admin/storefront-content/heroes/" + MEDIA_ID)
				.with(authority("STOREFRONT_CONTENT_READ")))
				.andExpect(status().isOk())
				.andExpect(header().string("Cache-Control", "no-store"))
				.andExpect(jsonPath("$.link.type").value("PRODUCT"))
				.andExpect(jsonPath("$.link.targetId").value(productId.toString()))
				.andExpect(jsonPath("$.link.ctaLabel").value("Comprar"));
	}

	/** Verifica o comportamento descrito pelo cenário {@code adminCanPreviewUnpublishedMediaWithoutMakingItPublic}. */
	@Test
	void adminCanPreviewUnpublishedMediaWithoutMakingItPublic() throws Exception {
		byte[] image = {(byte) 0x89, 0x50, 0x4e, 0x47};
		when(TestConfiguration.MEDIA.read(MEDIA_ID)).thenReturn(
				new StorefrontMediaStorage.StoredMediaContent("image/png", image));

		mvc.perform(get("/api/v1/admin/storefront-content/media/" + MEDIA_ID + "/content")
				.with(authority("STOREFRONT_CONTENT_READ")))
				.andExpect(status().isOk())
				.andExpect(header().string("Cache-Control", "no-store"))
				.andExpect(content().contentType("image/png"))
				.andExpect(content().bytes(image));

		verify(TestConfiguration.MEDIA).read(MEDIA_ID);
	}

	/** Verifica o comportamento descrito pelo cenário {@code mapsVersionConflictWithoutLeakingPersistenceDetails}. */
	@Test
	void mapsVersionConflictWithoutLeakingPersistenceDetails() throws Exception {
		when(TestConfiguration.HEROES.publish(any(), any()))
				.thenThrow(new ContentVersionConflictException(1, 2));
		String body = "{\"expectedVersion\":1,\"publishedFrom\":null,\"publishedUntil\":null}";

		mvc.perform(patch("/api/v1/admin/storefront-content/heroes/" + MEDIA_ID + "/publish")
				.with(csrf()).with(authority("STOREFRONT_CONTENT_PUBLISH"))
				.contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.error").value("STOREFRONT_CONTENT_CONFLICT"))
				.andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("SQL"))))
				.andExpect(header().exists("X-Correlation-ID"));
	}

	/** Verifica as rotas protegidas de desarquivamento e exclusão de Musas. */
	@Test
	void adminCanUnarchiveAndDeleteMusaWithDistinctPermissions() throws Exception {
		MusaFitAdminView draft = new MusaFitAdminView(MEDIA_ID, "musa-home", "Ana", null,
				null, MEDIA_ID, null, "Ana treinando", false, FocalPoint.centered(),
				ContentLink.none(), 2, PublicationStatus.DRAFT, null, null, 4,
				NOW, NOW, MEDIA_ID, MEDIA_ID);
		when(TestConfiguration.MUSAS.unarchive(MEDIA_ID, 3)).thenReturn(draft);

		mvc.perform(patch("/api/v1/admin/storefront-content/musas/" + MEDIA_ID + "/unarchive")
				.with(csrf()).with(authority("STOREFRONT_CONTENT_PUBLISH"))
				.contentType(MediaType.APPLICATION_JSON).content("{\"expectedVersion\":3}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("DRAFT"));
		verify(TestConfiguration.MUSAS).unarchive(MEDIA_ID, 3);

		mvc.perform(delete("/api/v1/admin/storefront-content/musas/" + MEDIA_ID)
				.queryParam("expectedVersion", "4").with(csrf())
				.with(authority("STOREFRONT_CONTENT_MANAGE")))
				.andExpect(status().isNoContent());
		verify(TestConfiguration.MUSAS).delete(MEDIA_ID, 4);
	}

	/** Verifica o comportamento descrito pelo cenário {@code authority}. */
	private static RequestPostProcessor authority(String permission) {
		return user("owner").authorities(new SimpleGrantedAuthority(permission));
	}

	@Configuration(proxyBeanMethods = false)
	@EnableWebMvc
	@EnableWebSecurity
	@EnableMethodSecurity
	@Import({StorefrontHomeController.class, StorefrontMediaContentController.class,
			AdminStorefrontHomeController.class, AdminHeroController.class,
			AdminMusaFitController.class, AdminStorefrontMediaController.class,
			StorefrontContentExceptionHandler.class})
	/** Documenta os cenários automatizados de {@code TestConfiguration}. */
	static class TestConfiguration {
		static final StorefrontHomeApplicationService HOMES = mock(StorefrontHomeApplicationService.class);
		static final HeroApplicationService HEROES = mock(HeroApplicationService.class);
		static final MusaFitApplicationService MUSAS = mock(MusaFitApplicationService.class);
		static final StorefrontMediaApplicationService MEDIA = mock(StorefrontMediaApplicationService.class);

		@Bean SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
			http.authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll());
			return http.build();
		}
		@Bean StorefrontHomeApplicationService homes() { return HOMES; }
		@Bean HeroApplicationService heroes() { return HEROES; }
		@Bean MusaFitApplicationService musas() { return MUSAS; }
		@Bean StorefrontMediaApplicationService media() { return MEDIA; }
		@Bean Clock clock() { return Clock.fixed(NOW, ZoneOffset.UTC); }
		@Bean com.spacefit.storefrontcontent.infrastructure.config.StorefrontContentProperties properties() {
			return new com.spacefit.storefrontcontent.infrastructure.config.StorefrontContentProperties();
		}
	}
}
