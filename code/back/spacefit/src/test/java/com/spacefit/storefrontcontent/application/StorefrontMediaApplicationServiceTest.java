package com.spacefit.storefrontcontent.application;

import com.spacefit.storefrontcontent.application.command.StorefrontMediaUploadCommand;
import com.spacefit.storefrontcontent.application.port.AfterCommitExecutor;
import com.spacefit.storefrontcontent.application.port.StorefrontContentIdGenerator;
import com.spacefit.storefrontcontent.application.port.StorefrontMediaRepository;
import com.spacefit.storefrontcontent.application.port.StorefrontMediaStorage;
import com.spacefit.storefrontcontent.application.port.StorefrontTechnicalContext;
import com.spacefit.storefrontcontent.domain.media.StorefrontMedia;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Documenta os cenários automatizados de {@code StorefrontMediaApplicationServiceTest}. */
class StorefrontMediaApplicationServiceTest {

	private static final Instant NOW = Instant.parse("2026-09-08T15:00:00Z");
	private static final UUID ACTOR = UUID.randomUUID();

	/** Verifica o comportamento descrito pelo cenário {@code removesStoredObjectWhenMetadataPersistenceFails}. */
	@Test
	void removesStoredObjectWhenMetadataPersistenceFails() {
		Fixture fixture = new Fixture();
		when(fixture.repository.save(any())).thenThrow(new IllegalStateException("database failure"));

		assertThrows(IllegalStateException.class, () -> fixture.service.upload(
				new StorefrontMediaUploadCommand("hero.png", "image/png", new byte[] {1})));

		verify(fixture.storage).delete("opaque-id");
	}

	/** Verifica o comportamento descrito pelo cenário {@code createsMetadataFromStorageResultAndDeletesUnusedContentOnlyAfterCommit}. */
	@Test
	void createsMetadataFromStorageResultAndDeletesUnusedContentOnlyAfterCommit() {
		Fixture fixture = new Fixture();
		when(fixture.repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
		var created = fixture.service.upload(
				new StorefrontMediaUploadCommand("hero.png", "image/png", new byte[] {1}));
		StorefrontMedia media = StorefrontMedia.create(fixture.mediaId, "opaque-id", "hero.png",
				"image/png", 1, 10, 20, "a".repeat(64), NOW, ACTOR);
		when(fixture.repository.findById(fixture.mediaId)).thenReturn(Optional.of(media));

		fixture.service.removeUnused(fixture.mediaId);

		assertEquals(fixture.mediaId, created.id());
		verify(fixture.context).audit("STOREFRONT_MEDIA_UPLOADED", "StorefrontMedia",
				fixture.mediaId.toString(), java.util.Map.of("contentType", "image/png",
						"sizeBytes", "1", "width", "10", "height", "20"));
		verify(fixture.context).audit("STOREFRONT_MEDIA_REMOVED", "StorefrontMedia",
				fixture.mediaId.toString(), java.util.Map.of());
		verify(fixture.repository).delete(media);
		verify(fixture.storage, never()).delete("opaque-id");
		fixture.afterCommit.run();
		verify(fixture.storage).delete("opaque-id");
	}

	/** Verifica o comportamento descrito pelo cenário {@code servesOnlyEffectivelyPublishedMediaAndUsesPersistedHashForItsImmutableEtag}. */
	@Test
	void servesOnlyEffectivelyPublishedMediaAndUsesPersistedHashForItsImmutableEtag() {
		Fixture fixture = new Fixture();
		StorefrontMedia media = StorefrontMedia.create(fixture.mediaId, "opaque-id", "hero.png",
				"image/png", 1, 10, 20, "a".repeat(64), NOW, ACTOR);
		when(fixture.repository.isPubliclyReferenced(fixture.mediaId, NOW)).thenReturn(true);
		when(fixture.repository.findById(fixture.mediaId)).thenReturn(Optional.of(media));
		when(fixture.storage.read("opaque-id")).thenReturn(
				new StorefrontMediaStorage.StoredMediaContent("image/png", new byte[] {1}, null));

		StorefrontMediaStorage.StoredMediaContent content = fixture.service.readPublic(fixture.mediaId);

		assertArrayEquals(new byte[] {1}, content.content());
		assertEquals("\"" + "a".repeat(64) + "\"", content.etag());
		when(fixture.repository.isPubliclyReferenced(fixture.mediaId, NOW)).thenReturn(false);
		assertThrows(StorefrontContentNotFoundException.class,
				() -> fixture.service.readPublic(fixture.mediaId));
	}

	/** Documenta os cenários automatizados de {@code Fixture}. */
	private static final class Fixture {
		private final UUID mediaId = UUID.randomUUID();
		private final StorefrontMediaRepository repository = mock(StorefrontMediaRepository.class);
		private final StorefrontMediaStorage storage = mock(StorefrontMediaStorage.class);
		private final StorefrontContentIdGenerator ids = mock(StorefrontContentIdGenerator.class);
		private final StorefrontTechnicalContext context = mock(StorefrontTechnicalContext.class);
		private final CapturingAfterCommit afterCommit = new CapturingAfterCommit();
		private final StorefrontMediaApplicationService service;

		/** Prepara o estado controlado necessário para os cenários de teste. */
		private Fixture() {
			when(ids.generate()).thenReturn(mediaId);
			when(context.requireActorId()).thenReturn(ACTOR);
			when(storage.store(any(), any(), any(), any())).thenReturn(
					new StorefrontMediaStorage.StoredMedia("opaque-id", "image/png", 1,
							10, 20, "a".repeat(64)));
			service = new StorefrontMediaApplicationService(repository, storage, ids, context,
					afterCommit, Clock.fixed(NOW, ZoneOffset.UTC));
		}
	}

	/** Documenta os cenários automatizados de {@code CapturingAfterCommit}. */
	private static final class CapturingAfterCommit implements AfterCommitExecutor {
		private Runnable action;
		/** {@inheritDoc} */
		@Override public void execute(Runnable action) { this.action = action; }
		/** Executa a ação capturada para simular a confirmação da transação. */
		private void run() { action.run(); }
	}
}
