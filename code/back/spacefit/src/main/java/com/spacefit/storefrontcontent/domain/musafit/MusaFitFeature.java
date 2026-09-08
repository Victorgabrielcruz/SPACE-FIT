package com.spacefit.storefrontcontent.domain.musafit;

import com.spacefit.storefrontcontent.domain.ContentLink;
import com.spacefit.storefrontcontent.domain.ContentPublicationStateException;
import com.spacefit.storefrontcontent.domain.DomainValidationException;
import com.spacefit.storefrontcontent.domain.FocalPoint;
import com.spacefit.storefrontcontent.domain.PublicationStatus;
import com.spacefit.storefrontcontent.domain.PublicationWindow;
import com.spacefit.storefrontcontent.domain.TextValues;

import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class MusaFitFeature {

	private final UUID id;
	private String internalName;
	private String name;
	private String subtitle;
	private String quote;
	private UUID desktopMediaId;
	private UUID mobileMediaId;
	private String imageAlt;
	private boolean decorativeImage;
	private FocalPoint focalPoint;
	private ContentLink link;
	private int position;
	private PublicationStatus status;
	private PublicationWindow publicationWindow;
	private final long version;
	private final Instant createdAt;
	private Instant updatedAt;
	private final UUID createdBy;
	private UUID updatedBy;

	private MusaFitFeature(UUID id, String internalName, String name, String subtitle, String quote,
			UUID desktopMediaId, UUID mobileMediaId, String imageAlt, boolean decorativeImage,
			FocalPoint focalPoint, ContentLink link, int position, PublicationStatus status,
			PublicationWindow publicationWindow, long version, Instant createdAt, Instant updatedAt,
			UUID createdBy, UUID updatedBy) {
		this.id = Objects.requireNonNull(id, "Musa Fit id is required");
		setEditorialContent(internalName, name, subtitle, quote, desktopMediaId, mobileMediaId,
				imageAlt, decorativeImage, focalPoint, link, position);
		this.status = Objects.requireNonNull(status, "Musa Fit publication status is required");
		this.publicationWindow = Objects.requireNonNull(publicationWindow,
				"Musa Fit publication window is required");
		if (version < 0) {
			throw new DomainValidationException("Musa Fit version cannot be negative");
		}
		this.version = version;
		this.createdAt = Objects.requireNonNull(createdAt, "Musa Fit creation timestamp is required");
		this.updatedAt = Objects.requireNonNull(updatedAt, "Musa Fit update timestamp is required");
		this.createdBy = Objects.requireNonNull(createdBy, "Musa Fit creator id is required");
		this.updatedBy = Objects.requireNonNull(updatedBy, "Musa Fit updater id is required");
		if (updatedAt.isBefore(createdAt)) {
			throw new DomainValidationException("Musa Fit update timestamp cannot precede creation");
		}
	}

	public static MusaFitFeature create(UUID id, String internalName, String name, String subtitle,
			String quote, UUID desktopMediaId, UUID mobileMediaId, String imageAlt,
			boolean decorativeImage, FocalPoint focalPoint, ContentLink link, int position,
			UUID actorId, Instant now) {
		return new MusaFitFeature(id, internalName, name, subtitle, quote, desktopMediaId,
				mobileMediaId, imageAlt, decorativeImage, focalPoint, link, position,
				PublicationStatus.DRAFT, PublicationWindow.unbounded(), 0, now, now, actorId, actorId);
	}

	public static MusaFitFeature restore(UUID id, String internalName, String name, String subtitle,
			String quote, UUID desktopMediaId, UUID mobileMediaId, String imageAlt,
			boolean decorativeImage, FocalPoint focalPoint, ContentLink link, int position,
			PublicationStatus status, Instant publishedFrom, Instant publishedUntil, long version,
			Instant createdAt, Instant updatedAt, UUID createdBy, UUID updatedBy) {
		return new MusaFitFeature(id, internalName, name, subtitle, quote, desktopMediaId,
				mobileMediaId, imageAlt, decorativeImage, focalPoint, link, position, status,
				new PublicationWindow(publishedFrom, publishedUntil), version,
				createdAt, updatedAt, createdBy, updatedBy);
	}

	public void update(String internalName, String name, String subtitle, String quote,
			UUID desktopMediaId, UUID mobileMediaId, String imageAlt, boolean decorativeImage,
			FocalPoint focalPoint, ContentLink link, int position, UUID actorId, Instant now) {
		requireNotArchived();
		requireMutation(actorId, now);
		setEditorialContent(internalName, name, subtitle, quote, desktopMediaId, mobileMediaId,
				imageAlt, decorativeImage, focalPoint, link, position);
		touch(actorId, now);
	}

	public void reorder(int position, UUID actorId, Instant now) {
		requireNotArchived();
		int candidate = requirePosition(position);
		if (candidate != this.position) {
			requireMutation(actorId, now);
			this.position = candidate;
			touch(actorId, now);
		}
	}

	public void publish(Instant publishedFrom, Instant publishedUntil, UUID actorId, Instant now) {
		if (status != PublicationStatus.DRAFT) {
			throw new ContentPublicationStateException("Only a draft Musa Fit feature can be published");
		}
		requireMutation(actorId, now);
		publicationWindow = new PublicationWindow(publishedFrom, publishedUntil);
		status = PublicationStatus.PUBLISHED;
		touch(actorId, now);
	}

	public boolean archive(UUID actorId, Instant now) {
		if (status == PublicationStatus.ARCHIVED) {
			return false;
		}
		if (status != PublicationStatus.PUBLISHED) {
			throw new ContentPublicationStateException("Only a published Musa Fit feature can be archived");
		}
		requireMutation(actorId, now);
		status = PublicationStatus.ARCHIVED;
		touch(actorId, now);
		return true;
	}

	public boolean effectivelyPublishedAt(Instant instant) {
		return status == PublicationStatus.PUBLISHED && publicationWindow.includes(instant);
	}

	public boolean effectivelyPublished(Clock clock) {
		return status == PublicationStatus.PUBLISHED && publicationWindow.includes(clock);
	}

	public void requireDeletable() {
		if (status != PublicationStatus.DRAFT) {
			throw new ContentPublicationStateException("A Musa Fit feature with publication history cannot be deleted");
		}
	}

	public static List<MusaFitFeature> publicOrder(Collection<MusaFitFeature> features, Instant referenceTime,
			int limit) {
		Objects.requireNonNull(features, "Musa Fit features are required");
		Objects.requireNonNull(referenceTime, "Musa Fit selection time is required");
		if (limit <= 0) {
			throw new DomainValidationException("Musa Fit public limit must be positive");
		}
		return features.stream().filter(Objects::nonNull)
				.filter(feature -> feature.effectivelyPublishedAt(referenceTime))
				.sorted(Comparator.comparingInt(MusaFitFeature::position).thenComparing(MusaFitFeature::id))
				.limit(limit).toList();
	}

	public static List<MusaFitFeature> publicOrder(Collection<MusaFitFeature> features, Clock clock, int limit) {
		return publicOrder(features,
				Objects.requireNonNull(clock, "Musa Fit selection clock is required").instant(), limit);
	}

	public static void validateActivePositions(Collection<MusaFitFeature> features) {
		Objects.requireNonNull(features, "Musa Fit features are required");
		Set<Integer> activePositions = new HashSet<>();
		for (MusaFitFeature feature : features) {
			if (feature == null) {
				throw new DomainValidationException("Musa Fit features cannot contain null");
			}
			if (feature.status != PublicationStatus.ARCHIVED && !activePositions.add(feature.position)) {
				throw new DomainValidationException("Non-archived Musa Fit positions must be unique");
			}
		}
	}

	private void setEditorialContent(String internalName, String name, String subtitle, String quote,
			UUID desktopMediaId, UUID mobileMediaId, String imageAlt, boolean decorativeImage,
			FocalPoint focalPoint, ContentLink link, int position) {
		String candidateInternalName = TextValues.required(internalName, 120, "Musa Fit internal name");
		String candidateName = TextValues.required(name, 120, "Musa Fit name");
		String candidateSubtitle = TextValues.optional(subtitle, 160, "Musa Fit subtitle");
		String candidateQuote = TextValues.optional(quote, 600, "Musa Fit quote");
		UUID candidateDesktopMediaId = Objects.requireNonNull(desktopMediaId,
				"Musa Fit desktop media id is required");
		String candidateImageAlt = validateImageAlt(imageAlt, decorativeImage);
		FocalPoint candidateFocalPoint = Objects.requireNonNull(focalPoint, "Musa Fit focal point is required");
		ContentLink candidateLink = Objects.requireNonNull(link, "Musa Fit content link is required");
		int candidatePosition = requirePosition(position);
		this.internalName = candidateInternalName;
		this.name = candidateName;
		this.subtitle = candidateSubtitle;
		this.quote = candidateQuote;
		this.desktopMediaId = candidateDesktopMediaId;
		this.mobileMediaId = mobileMediaId;
		this.decorativeImage = decorativeImage;
		this.imageAlt = candidateImageAlt;
		this.focalPoint = candidateFocalPoint;
		this.link = candidateLink;
		this.position = candidatePosition;
	}

	private static String validateImageAlt(String imageAlt, boolean decorativeImage) {
		String normalized = TextValues.optional(imageAlt, 180, "Musa Fit image alt text");
		if (decorativeImage && normalized != null) {
			throw new DomainValidationException("A decorative Musa Fit image cannot have alt text");
		}
		if (!decorativeImage && normalized == null) {
			throw new DomainValidationException("A non-decorative Musa Fit image requires alt text");
		}
		return normalized;
	}

	private static int requirePosition(int position) {
		if (position < 0) {
			throw new DomainValidationException("Musa Fit position cannot be negative");
		}
		return position;
	}

	private void requireNotArchived() {
		if (status == PublicationStatus.ARCHIVED) {
			throw new ContentPublicationStateException("An archived Musa Fit feature cannot be changed or reactivated");
		}
	}

	private void requireMutation(UUID actorId, Instant now) {
		Objects.requireNonNull(actorId, "Musa Fit actor id is required");
		Objects.requireNonNull(now, "Current timestamp is required");
		if (now.isBefore(updatedAt)) {
			throw new DomainValidationException("Musa Fit update timestamp cannot move backwards");
		}
	}

	private void touch(UUID actorId, Instant now) {
		updatedBy = actorId;
		updatedAt = now;
	}

	public UUID id() { return id; }
	public String internalName() { return internalName; }
	public String name() { return name; }
	public String subtitle() { return subtitle; }
	public String quote() { return quote; }
	public UUID desktopMediaId() { return desktopMediaId; }
	public UUID mobileMediaId() { return mobileMediaId; }
	public UUID effectiveMobileMediaId() { return mobileMediaId == null ? desktopMediaId : mobileMediaId; }
	public String imageAlt() { return imageAlt; }
	public boolean decorativeImage() { return decorativeImage; }
	public FocalPoint focalPoint() { return focalPoint; }
	public ContentLink link() { return link; }
	public int position() { return position; }
	public PublicationStatus status() { return status; }
	public Instant publishedFrom() { return publicationWindow.from(); }
	public Instant publishedUntil() { return publicationWindow.until(); }
	public long version() { return version; }
	public Instant createdAt() { return createdAt; }
	public Instant updatedAt() { return updatedAt; }
	public UUID createdBy() { return createdBy; }
	public UUID updatedBy() { return updatedBy; }
}
