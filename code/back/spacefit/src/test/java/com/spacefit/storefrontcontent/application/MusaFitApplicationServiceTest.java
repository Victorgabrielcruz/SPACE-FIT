package com.spacefit.storefrontcontent.application;

import com.spacefit.catalog.CatalogStorefrontApi;
import com.spacefit.storefrontcontent.application.command.ReorderMusaFitCommand;
import com.spacefit.storefrontcontent.application.port.AfterCommitExecutor;
import com.spacefit.storefrontcontent.application.port.MusaFitFeatureRepository;
import com.spacefit.storefrontcontent.application.port.StorefrontContentIdGenerator;
import com.spacefit.storefrontcontent.application.port.StorefrontHomeCache;
import com.spacefit.storefrontcontent.application.port.StorefrontMediaRepository;
import com.spacefit.storefrontcontent.application.port.StorefrontTechnicalContext;
import com.spacefit.storefrontcontent.domain.ContentLink;
import com.spacefit.storefrontcontent.domain.FocalPoint;
import com.spacefit.storefrontcontent.domain.musafit.MusaFitFeature;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MusaFitApplicationServiceTest {

	private static final Instant NOW = Instant.parse("2026-09-08T15:00:00Z");
	private static final UUID ACTOR = UUID.randomUUID();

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
	}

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

	private static MusaFitApplicationService service(MusaFitFeatureRepository repository,
			StorefrontTechnicalContext context) {
		return new MusaFitApplicationService(repository, mock(StorefrontMediaRepository.class),
				mock(CatalogStorefrontApi.class), mock(StorefrontContentIdGenerator.class), context,
				mock(StorefrontHomeCache.class), Runnable::run, Clock.fixed(NOW, ZoneOffset.UTC));
	}

	private static StorefrontTechnicalContext context() {
		StorefrontTechnicalContext context = mock(StorefrontTechnicalContext.class);
		when(context.requireActorId()).thenReturn(ACTOR);
		when(context.correlationId()).thenReturn(UUID.randomUUID());
		return context;
	}

	private static MusaFitFeature feature(int position) {
		return MusaFitFeature.create(UUID.randomUUID(), "Musa", "Ana", null, null,
				UUID.randomUUID(), null, "Alt", false, FocalPoint.centered(), ContentLink.none(),
				position, ACTOR, NOW);
	}
}
