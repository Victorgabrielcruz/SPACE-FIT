package com.spacefit.storefrontcontent.infrastructure.persistence;

import com.spacefit.storefrontcontent.domain.ContentLink;
import com.spacefit.storefrontcontent.domain.ContentLinkType;
import com.spacefit.storefrontcontent.domain.PublicationStatus;
import com.spacefit.storefrontcontent.domain.hero.HeroBanner;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "hero_banner", schema = "storefront_content")
class HeroBannerEntity {

	@Id private UUID id;
	@Column(name = "internal_name", nullable = false, length = 120) private String internalName;
	@Column(length = 60) private String eyebrow;
	@Column(nullable = false, length = 160) private String title;
	@Column(length = 500) private String description;
	@Column(name = "desktop_media_id", nullable = false) private UUID desktopMediaId;
	@Column(name = "mobile_media_id") private UUID mobileMediaId;
	@Column(name = "image_alt", length = 180) private String imageAlt;
	@Column(name = "decorative_image", nullable = false) private boolean decorativeImage;
	@Column(name = "focal_x", nullable = false) private int focalX;
	@Column(name = "focal_y", nullable = false) private int focalY;
	@Enumerated(EnumType.STRING) @Column(name = "link_type", nullable = false, length = 32) private ContentLinkType linkType;
	@Column(name = "link_target_id") private UUID linkTargetId;
	@Column(name = "internal_path", length = 512) private String internalPath;
	@Column(name = "cta_label", length = 40) private String ctaLabel;
	@Enumerated(EnumType.STRING) @Column(nullable = false, length = 16) private PublicationStatus status;
	@Column(name = "published_from") private Instant publishedFrom;
	@Column(name = "published_until") private Instant publishedUntil;
	@Column(nullable = false) private int priority;
	@Version @Column(nullable = false) private long version;
	@Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
	@Column(name = "updated_at", nullable = false) private Instant updatedAt;
	@Column(name = "created_by", nullable = false, updatable = false) private UUID createdBy;
	@Column(name = "updated_by", nullable = false) private UUID updatedBy;

	protected HeroBannerEntity() {}
	HeroBannerEntity(HeroBanner hero) {
		id = hero.id(); version = hero.version(); createdAt = hero.createdAt(); createdBy = hero.createdBy();
		apply(hero);
	}

	void apply(HeroBanner hero) {
		internalName = hero.internalName(); eyebrow = hero.eyebrow(); title = hero.title();
		description = hero.description(); desktopMediaId = hero.desktopMediaId(); mobileMediaId = hero.mobileMediaId();
		imageAlt = hero.imageAlt(); decorativeImage = hero.decorativeImage(); focalX = hero.focalPoint().x();
		focalY = hero.focalPoint().y(); ContentLink link = hero.link(); linkType = link.type();
		linkTargetId = link.targetId(); internalPath = link.internalPath(); ctaLabel = link.ctaLabel();
		status = hero.status(); publishedFrom = hero.publishedFrom(); publishedUntil = hero.publishedUntil();
		priority = hero.priority(); updatedAt = hero.updatedAt(); updatedBy = hero.updatedBy();
	}

	UUID id() { return id; }
	String internalName() { return internalName; }
	String eyebrow() { return eyebrow; }
	String title() { return title; }
	String description() { return description; }
	UUID desktopMediaId() { return desktopMediaId; }
	UUID mobileMediaId() { return mobileMediaId; }
	String imageAlt() { return imageAlt; }
	boolean decorativeImage() { return decorativeImage; }
	int focalX() { return focalX; }
	int focalY() { return focalY; }
	ContentLinkType linkType() { return linkType; }
	UUID linkTargetId() { return linkTargetId; }
	String internalPath() { return internalPath; }
	String ctaLabel() { return ctaLabel; }
	PublicationStatus status() { return status; }
	Instant publishedFrom() { return publishedFrom; }
	Instant publishedUntil() { return publishedUntil; }
	int priority() { return priority; }
	long version() { return version; }
	Instant createdAt() { return createdAt; }
	Instant updatedAt() { return updatedAt; }
	UUID createdBy() { return createdBy; }
	UUID updatedBy() { return updatedBy; }
}
