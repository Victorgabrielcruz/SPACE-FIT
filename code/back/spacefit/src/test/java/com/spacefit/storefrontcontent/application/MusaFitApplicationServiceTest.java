package com.spacefit.storefrontcontent.application;

import com.spacefit.catalog.CatalogStorefrontApi;
import com.spacefit.storefrontcontent.application.command.MusaFitDraftCommand;
import com.spacefit.storefrontcontent.application.command.ReorderMusaFitCommand;
import com.spacefit.storefrontcontent.application.command.PublicationCommand;
import com.spacefit.storefrontcontent.application.port.MusaFitFeatureRepository;
import com.spacefit.storefrontcontent.application.port.StorefrontContentIdGenerator;
import com.spacefit.storefrontcontent.application.port.StorefrontContentEventPublisher;
import com.spacefit.storefrontcontent.application.port.StorefrontMediaRepository;
import com.spacefit.storefrontcontent.application.port.StorefrontTechnicalContext;
import com.spacefit.storefrontcontent.domain.ContentLink;
import com.spacefit.storefrontcontent.domain.FocalPoint;
import com.spacefit.storefrontcontent.domain.PublicationStatus;
import com.spacefit.storefrontcontent.domain.media.StorefrontMedia;
import com.spacefit.storefrontcontent.domain.musafit.MusaFitFeature;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Documenta os cenários automatizados de {@code MusaFitApplicationServiceTest}. */
class MusaFitApplicationServiceTest {

	private static final Instant NOW = Instant.parse("2026-09-08T15:00:00Z");
	private static final UUID ACTOR = UUID.randomUUID();

	/** Verifica o comportamento descrito pelo cenário {@code reordersTheCompleteLockedSetThroughTwoPhasePort}. */
	@Test
	void reordersTheCompleteLockedSetThroughTwoPhasePort() {
		MusaFitFeatureRepository repository = mock(MusaFitFeatureRepository.class);
		MusaFitFeature first = feature(0);
		MusaFitFeature second = feature(1);
		when(repository.findAllForUpdate()).thenReturn(List.of(first, second));
		when(repository.reorderInTwoPhases(any())).thenAnswer(invocation -> invocation.getArgument(0));
		StorefrontTechnicalContext context = context();
		MusaFitApplicationService service = service(repository, context);

		var result = service.reorder(new ReorderMusaFitCommand(List.of(second.id(), first.id())));

		assertEquals(second.id(), result.get(0).id());
		assertEquals(0, second.position());
		assertEquals(1, first.position());
		verify(repository).reorderInTwoPhases(List.of(first, second));
		verify(context).audit("STOREFRONT_MUSA_FIT_REORDERED", "MusaFitCollection",
				"active", java.util.Map.of("itemCount", "2"));
	}

	/** Verifica o comportamento descrito pelo cenário {@code rejectsPartialReorderBeforePersistence}. */
	@Test
	void rejectsPartialReorderBeforePersistence() {
		MusaFitFeatureRepository repository = mock(MusaFitFeatureRepository.class);
		MusaFitFeature first = feature(0);
		MusaFitFeature second = feature(1);
		when(repository.findAllForUpdate()).thenReturn(List.of(first, second));
		MusaFitApplicationService service = service(repository, context());

		assertThrows(com.spacefit.storefrontcontent.domain.DomainValidationException.class,
				() -> service.reorder(new ReorderMusaFitCommand(List.of(first.id()))));
 	}

	/** Verifica o comportamento descrito pelo cenário {@code publishesAndArchivesWithMinimalAuditRecords}. */
	@Test
	void publishesAndArchivesWithMinimalAuditRecords() {
		MusaFitFeatureRepository repository = mock(MusaFitFeatureRepository.class);
		StorefrontMediaRepository media = mock(StorefrontMediaRepository.class);
		StorefrontTechnicalContext context = context();
		MusaFitFeature feature = feature(0);
		when(repository.findByIdForUpdate(feature.id())).thenReturn(Optional.of(feature));
		when(repository.save(feature)).thenReturn(feature);
		when(media.findById(feature.desktopMediaId())).thenReturn(Optional.of(StorefrontMedia.create(
				feature.desktopMediaId(), "opaque", "musa.png", "image/png", 1, 10, 10,
				"a".repeat(64), NOW, ACTOR)));
		MusaFitApplicationService service = new MusaFitApplicationService(repository, media,
				mock(CatalogStorefrontApi.class), mock(StorefrontContentIdGenerator.class), context,
				mock(StorefrontContentEventPublisher.class), Clock.fixed(NOW, ZoneOffset.UTC));

		var published = service.publish(feature.id(), new PublicationCommand(0, null, null));
		var archived = service.archive(feature.id(), published.version());

		assertEquals(PublicationStatus.ARCHIVED, archived.status());
		verify(context).audit("STOREFRONT_MUSA_FIT_PUBLISHED", "MusaFitFeature",
				feature.id().toString(), java.util.Map.of("status", "PUBLISHED"));
		verify(context).audit("STOREFRONT_MUSA_FIT_ARCHIVED", "MusaFitFeature",
				feature.id().toString(), java.util.Map.of("status", "ARCHIVED"));
	}

	@Test
	void updatesPublishedMusaAndInvalidatesTheStorefrontHome() {
		MusaFitFeatureRepository repository = mock(MusaFitFeatureRepository.class);
		StorefrontMediaRepository media = mock(StorefrontMediaRepository.class);
		StorefrontTechnicalContext context = context();
		StorefrontContentEventPublisher events = mock(StorefrontContentEventPublisher.class);
		MusaFitFeature feature = MusaFitFeature.create(UUID.randomUUID(), "Musa", "Ana", null,
				null, UUID.randomUUID(), null, "Alt", false, FocalPoint.centered(),
				ContentLink.none(), 0, ACTOR, NOW.minusSeconds(10));
		feature.publish(null, null, ACTOR, NOW.minusSeconds(5));
		when(repository.findByIdForUpdate(feature.id())).thenReturn(Optional.of(feature));
		when(repository.findAll()).thenReturn(List.of(feature));
		when(repository.save(feature)).thenReturn(feature);
		when(media.findById(feature.desktopMediaId())).thenReturn(Optional.of(StorefrontMedia.create(
				feature.desktopMediaId(), "opaque", "musa.png", "image/png", 1, 10, 10,
				"a".repeat(64), NOW, ACTOR)));
		MusaFitApplicationService service = new MusaFitApplicationService(repository, media,
				mock(CatalogStorefrontApi.class), mock(StorefrontContentIdGenerator.class), context,
				events, Clock.fixed(NOW, ZoneOffset.UTC));

		var result = service.updateDraft(feature.id(), feature.version(),
				new MusaFitDraftCommand("Musa", "Ana atualizada", null, null,
						feature.desktopMediaId(), null, "Alt", false, FocalPoint.centered(),
						ContentLink.none(), 0));

		assertEquals(PublicationStatus.PUBLISHED, result.status());
		assertEquals("Ana atualizada", result.name());
		verify(events).homeContentChanged(any());
	}

	/** Desarquiva no fim da ordem ativa e permite excluir o novo rascunho. */
	@Test
	void unarchivesAtTheEndAndDeletesWithAuditRecords() {
		MusaFitFeatureRepository repository = mock(MusaFitFeatureRepository.class);
		StorefrontTechnicalContext context = context();
		MusaFitFeature active = feature(4);
		MusaFitFeature archived = feature(1);
		archived.publish(null, null, ACTOR, NOW);
		archived.archive(ACTOR, NOW);
		when(repository.findAllForUpdate()).thenReturn(List.of(active, archived));
		when(repository.save(archived)).thenReturn(archived);
		MusaFitApplicationService service = service(repository, context);

		var restored = service.unarchive(archived.id(), archived.version());

		assertEquals(PublicationStatus.DRAFT, restored.status());
		assertEquals(5, restored.position());
		verify(context).audit("STOREFRONT_MUSA_FIT_UNARCHIVED", "MusaFitFeature",
				archived.id().toString(), java.util.Map.of("status", "DRAFT"));

		when(repository.findByIdForUpdate(archived.id())).thenReturn(Optional.of(archived));
		service.delete(archived.id(), archived.version());

		verify(repository).delete(archived);
		verify(context).audit("STOREFRONT_MUSA_FIT_DELETED", "MusaFitFeature",
				archived.id().toString(), java.util.Map.of("status", "DRAFT"));
	}

	/** Verifica o comportamento descrito pelo cenário {@code service}. */
	private static MusaFitApplicationService service(MusaFitFeatureRepository repository,
			StorefrontTechnicalContext context) {
		return new MusaFitApplicationService(repository, mock(StorefrontMediaRepository.class),
				mock(CatalogStorefrontApi.class), mock(StorefrontContentIdGenerator.class), context,
				mock(StorefrontContentEventPublisher.class), Clock.fixed(NOW, ZoneOffset.UTC));
	}

	/** Verifica o comportamento descrito pelo cenário {@code context}. */
	private static StorefrontTechnicalContext context() {
		StorefrontTechnicalContext context = mock(StorefrontTechnicalContext.class);
		when(context.requireActorId()).thenReturn(ACTOR);
		when(context.correlationId()).thenReturn(UUID.randomUUID());
		return context;
	}

	/** Verifica o comportamento descrito pelo cenário {@code feature}. */
	private static MusaFitFeature feature(int position) {
		return MusaFitFeature.create(UUID.randomUUID(), "Musa", "Ana", null, null,
				UUID.randomUUID(), null, "Alt", false, FocalPoint.centered(), ContentLink.none(),
				position, ACTOR, NOW);
	}
}
