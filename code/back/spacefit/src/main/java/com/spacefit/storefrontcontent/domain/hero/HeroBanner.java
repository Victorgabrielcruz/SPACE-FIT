package com.spacefit.storefrontcontent.domain.hero;

import com.spacefit.storefrontcontent.domain.ContentLink;
import com.spacefit.storefrontcontent.domain.ContentPublicationStateException;
import com.spacefit.storefrontcontent.domain.DomainValidationException;
import com.spacefit.storefrontcontent.domain.FocalPoint;
import com.spacefit.storefrontcontent.domain.PublicationStatus;
import com.spacefit.storefrontcontent.domain.PublicationWindow;
import com.spacefit.storefrontcontent.domain.TextValues;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class HeroBanner {

	private final UUID id;
	private String internalName;
	private String eyebrow;
	private String title;
	private String description;
	private UUID desktopMediaId;
	private UUID mobileMediaId;
	private String imageAlt;
	private boolean decorativeImage;
	private FocalPoint focalPoint;
	private ContentLink link;
	private PublicationStatus status;
	private PublicationWindow publicationWindow;
	private int priority;
	private final long version;
	private final Instant createdAt;
	private Instant updatedAt;
	private final UUID createdBy;
	private UUID updatedBy;

	private HeroBanner(UUID id, String internalName, String eyebrow, String title, String description,
			UUID desktopMediaId, UUID mobileMediaId, String imageAlt, boolean decorativeImage,
			FocalPoint focalPoint, ContentLink link, PublicationStatus status,
			PublicationWindow publicationWindow, int priority, long version, Instant createdAt,
			Instant updatedAt, UUID createdBy, UUID updatedBy) {
		this.id = Objects.requireNonNull(id, "Hero id is required");
		setEditorialContent(internalName, eyebrow, title, description, desktopMediaId,
				mobileMediaId, imageAlt, decorativeImage, focalPoint, link, priority);
		this.status = Objects.requireNonNull(status, "Hero publication status is required");
		this.publicationWindow = Objects.requireNonNull(publicationWindow, "Hero publication window is required");
		if (version < 0) {
			throw new DomainValidationException("Hero version cannot be negative");
		}
		this.version = version;
		this.createdAt = Objects.requireNonNull(createdAt, "Hero creation timestamp is required");
		this.updatedAt = Objects.requireNonNull(updatedAt, "Hero update timestamp is required");
		this.createdBy = Objects.requireNonNull(createdBy, "Hero creator id is required");
		this.updatedBy = Objects.requireNonNull(updatedBy, "Hero updater id is required");
		if (updatedAt.isBefore(createdAt)) {
			throw new DomainValidationException("Hero update timestamp cannot precede creation");
		}
	}

	public static HeroBanner create(UUID id, String internalName, String eyebrow, String title,
			String description, UUID desktopMediaId, UUID mobileMediaId, String imageAlt,
			boolean decorativeImage, FocalPoint focalPoint, ContentLink link, int priority,
			UUID actorId, Instant now) {
		return new HeroBanner(id, internalName, eyebrow, title, description, desktopMediaId,
				mobileMediaId, imageAlt, decorativeImage, focalPoint, link, PublicationStatus.DRAFT,
				PublicationWindow.unbounded(), priority, 0, now, now, actorId, actorId);
	}

	public static HeroBanner restore(UUID id, String internalName, String eyebrow, String title,
			String description, UUID desktopMediaId, UUID mobileMediaId, String imageAlt,
			boolean decorativeImage, FocalPoint focalPoint, ContentLink link, PublicationStatus status,
			Instant publishedFrom, Instant publishedUntil, int priority, long version,
			Instant createdAt, Instant updatedAt, UUID createdBy, UUID updatedBy) {
		return new HeroBanner(id, internalName, eyebrow, title, description, desktopMediaId,
				mobileMediaId, imageAlt, decorativeImage, focalPoint, link, status,
				new PublicationWindow(publishedFrom, publishedUntil), priority, version,
				createdAt, updatedAt, createdBy, updatedBy);
	}

	public void update(String internalName, String eyebrow, String title, String description,
			UUID desktopMediaId, UUID mobileMediaId, String imageAlt, boolean decorativeImage,
			FocalPoint focalPoint, ContentLink link, int priority, UUID actorId, Instant now) {
		requireNotArchived();
		requireMutation(actorId, now);
		setEditorialContent(internalName, eyebrow, title, description, desktopMediaId,
				mobileMediaId, imageAlt, decorativeImage, focalPoint, link, priority);
		touch(actorId, now);
	}

	public void publish(Instant publishedFrom, Instant publishedUntil, UUID actorId, Instant now) {
		if (status != PublicationStatus.DRAFT) {
			throw new ContentPublicationStateException("Only a draft Hero can be published");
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
			throw new ContentPublicationStateException("Only a published Hero can be archived");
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
			throw new ContentPublicationStateException("A Hero with publication history cannot be deleted");
		}
	}

	private void setEditorialContent(String internalName, String eyebrow, String title,
			String description, UUID desktopMediaId, UUID mobileMediaId, String imageAlt,
			boolean decorativeImage, FocalPoint focalPoint, ContentLink link, int priority) {
		String candidateInternalName = TextValues.required(internalName, 120, "Hero internal name");
		String candidateEyebrow = TextValues.optional(eyebrow, 60, "Hero eyebrow");
		String candidateTitle = TextValues.required(title, 160, "Hero title");
		String candidateDescription = TextValues.optional(description, 500, "Hero description");
		UUID candidateDesktopMediaId = Objects.requireNonNull(desktopMediaId, "Hero desktop media id is required");
		String candidateImageAlt = validateImageAlt(imageAlt, decorativeImage);
		FocalPoint candidateFocalPoint = Objects.requireNonNull(focalPoint, "Hero focal point is required");
		ContentLink candidateLink = Objects.requireNonNull(link, "Hero content link is required");
		if (priority < 0) {
			throw new DomainValidationException("Hero priority cannot be negative");
		}
		this.internalName = candidateInternalName;
		this.eyebrow = candidateEyebrow;
		this.title = candidateTitle;
		this.description = candidateDescription;
		this.desktopMediaId = candidateDesktopMediaId;
		this.mobileMediaId = mobileMediaId;
		this.decorativeImage = decorativeImage;
		this.imageAlt = candidateImageAlt;
		this.focalPoint = candidateFocalPoint;
		this.link = candidateLink;
		this.priority = priority;
	}

	private static String validateImageAlt(String imageAlt, boolean decorativeImage) {
		String normalized = TextValues.optional(imageAlt, 180, "Hero image alt text");
		if (decorativeImage && normalized != null) {
			throw new DomainValidationException("A decorative Hero image cannot have alt text");
		}
		if (!decorativeImage && normalized == null) {
			throw new DomainValidationException("A non-decorative Hero image requires alt text");
		}
		return normalized;
	}

	private void requireNotArchived() {
		if (status == PublicationStatus.ARCHIVED) {
			throw new ContentPublicationStateException("An archived Hero cannot be changed or reactivated");
		}
	}

	private void requireMutation(UUID actorId, Instant now) {
		Objects.requireNonNull(actorId, "Hero actor id is required");
		Objects.requireNonNull(now, "Current timestamp is required");
		if (now.isBefore(updatedAt)) {
			throw new DomainValidationException("Hero update timestamp cannot move backwards");
		}
	}

	private void touch(UUID actorId, Instant now) {
		updatedBy = actorId;
		updatedAt = now;
	}

	public UUID id() { return id; }
	public String internalName() { return internalName; }
	public String eyebrow() { return eyebrow; }
	public String title() { return title; }
	public String description() { return description; }
	public UUID desktopMediaId() { return desktopMediaId; }
	public UUID mobileMediaId() { return mobileMediaId; }
	public UUID effectiveMobileMediaId() { return mobileMediaId == null ? desktopMediaId : mobileMediaId; }
	public String imageAlt() { return imageAlt; }
	public boolean decorativeImage() { return decorativeImage; }
	public FocalPoint focalPoint() { return focalPoint; }
	public ContentLink link() { return link; }
	public PublicationStatus status() { return status; }
	public Instant publishedFrom() { return publicationWindow.from(); }
	public Instant publishedUntil() { return publicationWindow.until(); }
	public int priority() { return priority; }
	public long version() { return version; }
	public Instant createdAt() { return createdAt; }
	public Instant updatedAt() { return updatedAt; }
	public UUID createdBy() { return createdBy; }
	public UUID updatedBy() { return updatedBy; }
}
