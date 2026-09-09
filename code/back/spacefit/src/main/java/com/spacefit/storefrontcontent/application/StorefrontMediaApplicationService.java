package com.spacefit.storefrontcontent.application;

import com.spacefit.storefrontcontent.application.command.StorefrontMediaUploadCommand;
import com.spacefit.storefrontcontent.application.model.StorefrontMediaAdminView;
import com.spacefit.storefrontcontent.application.port.AfterCommitExecutor;
import com.spacefit.storefrontcontent.application.port.StorefrontContentIdGenerator;
import com.spacefit.storefrontcontent.application.port.StorefrontMediaRepository;
import com.spacefit.storefrontcontent.application.port.StorefrontMediaStorage;
import com.spacefit.storefrontcontent.application.port.StorefrontTechnicalContext;
import com.spacefit.storefrontcontent.domain.DomainValidationException;
import com.spacefit.storefrontcontent.domain.media.StorefrontMedia;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class StorefrontMediaApplicationService {

	private final StorefrontMediaRepository media;
	private final StorefrontMediaStorage storage;
	private final StorefrontContentIdGenerator ids;
	private final StorefrontTechnicalContext technicalContext;
	private final AfterCommitExecutor afterCommit;
	private final Clock clock;

	public StorefrontMediaApplicationService(StorefrontMediaRepository media,
			StorefrontMediaStorage storage, StorefrontContentIdGenerator ids,
			StorefrontTechnicalContext technicalContext, AfterCommitExecutor afterCommit, Clock clock) {
		this.media = media;
		this.storage = storage;
		this.ids = ids;
		this.technicalContext = technicalContext;
		this.afterCommit = afterCommit;
		this.clock = clock;
	}

	@Transactional
	public StorefrontMediaAdminView upload(StorefrontMediaUploadCommand command) {
		Objects.requireNonNull(command, "Storefront media upload command is required");
		if (command.content() == null || command.content().length == 0) {
			throw new DomainValidationException("Storefront media content is required");
		}
		UUID mediaId = ids.generate();
		StorefrontMediaStorage.StoredMedia stored = storage.store(mediaId, command.originalFileName(),
				command.contentType(), command.content());
		try {
			StorefrontMedia created = StorefrontMedia.create(mediaId, stored.storageId(),
					command.originalFileName(), stored.contentType(), stored.sizeBytes(), stored.width(),
					stored.height(), stored.sha256(), clock.instant(), technicalContext.requireActorId());
			return StorefrontMediaAdminView.from(media.save(created));
		} catch (RuntimeException exception) {
			try {
				storage.delete(stored.storageId());
			} catch (RuntimeException cleanupFailure) {
				exception.addSuppressed(cleanupFailure);
			}
			throw exception;
		}
	}

	@Transactional(readOnly = true)
	public StorefrontMediaStorage.StoredMediaContent read(UUID mediaId) {
		StorefrontMedia selectedMedia = media(mediaId);
		StorefrontMediaStorage.StoredMediaContent content = storage.read(selectedMedia.storageId());
		return new StorefrontMediaStorage.StoredMediaContent(
				content.contentType(), content.content(),
				selectedMedia.sha256() == null ? content.sha256() : selectedMedia.sha256());
	}

	@Transactional(readOnly = true)
	public StorefrontMediaStorage.StoredMediaContent readPublic(UUID mediaId) {
		if (!media.isPubliclyReferenced(mediaId, clock.instant())) {
			throw new StorefrontContentNotFoundException("Published storefront media", mediaId);
		}
		return read(mediaId);
	}

	@Transactional(readOnly = true)
	public List<StorefrontMediaAdminView> list() {
		return media.findAll().stream()
				.sorted(Comparator.comparing(StorefrontMedia::createdAt).reversed()
						.thenComparing(StorefrontMedia::id))
				.map(StorefrontMediaAdminView::from).toList();
	}

	@Transactional
	public void removeUnused(UUID mediaId) {
		StorefrontMedia selected = media(mediaId);
		selected.requireRemovable(media.isReferenced(mediaId));
		media.delete(selected);
		afterCommit.execute(() -> storage.delete(selected.storageId()));
	}

	private StorefrontMedia media(UUID mediaId) {
		Objects.requireNonNull(mediaId, "Storefront media id is required");
		return media.findById(mediaId)
				.orElseThrow(() -> new StorefrontContentNotFoundException("Storefront media", mediaId));
	}
}
