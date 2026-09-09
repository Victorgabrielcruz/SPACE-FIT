package com.spacefit.storefrontcontent.infrastructure.persistence;

import com.spacefit.storefrontcontent.domain.ContentLink;
import com.spacefit.storefrontcontent.domain.ContentLinkType;
import com.spacefit.storefrontcontent.domain.PublicationStatus;
import com.spacefit.storefrontcontent.domain.musafit.MusaFitFeature;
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
@Table(name = "musa_fit_feature", schema = "storefront_content")
class MusaFitFeatureEntity {

	@Id private UUID id;
	@Column(name = "internal_name", nullable = false, length = 120) private String internalName;
	@Column(nullable = false, length = 120) private String name;
	@Column(length = 160) private String subtitle;
	@Column(length = 600) private String quote;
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
	@Column(nullable = false) private int position;
	@Enumerated(EnumType.STRING) @Column(nullable = false, length = 16) private PublicationStatus status;
	@Column(name = "published_from") private Instant publishedFrom;
	@Column(name = "published_until") private Instant publishedUntil;
	@Version @Column(nullable = false) private long version;
	@Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
	@Column(name = "updated_at", nullable = false) private Instant updatedAt;
	@Column(name = "created_by", nullable = false, updatable = false) private UUID createdBy;
	@Column(name = "updated_by", nullable = false) private UUID updatedBy;

	protected MusaFitFeatureEntity() {}
	MusaFitFeatureEntity(MusaFitFeature feature) {
		id = feature.id(); version = feature.version(); createdAt = feature.createdAt(); createdBy = feature.createdBy();
		apply(feature);
	}

	void apply(MusaFitFeature feature) {
		internalName = feature.internalName(); name = feature.name(); subtitle = feature.subtitle(); quote = feature.quote();
		desktopMediaId = feature.desktopMediaId(); mobileMediaId = feature.mobileMediaId(); imageAlt = feature.imageAlt();
		decorativeImage = feature.decorativeImage(); focalX = feature.focalPoint().x(); focalY = feature.focalPoint().y();
		ContentLink link = feature.link(); linkType = link.type(); linkTargetId = link.targetId();
		internalPath = link.internalPath(); ctaLabel = link.ctaLabel(); position = feature.position();
		status = feature.status(); publishedFrom = feature.publishedFrom(); publishedUntil = feature.publishedUntil();
		updatedAt = feature.updatedAt(); updatedBy = feature.updatedBy();
	}

	void temporaryPosition(int value) { position = value; }
	UUID id() { return id; }
	String internalName() { return internalName; }
	String name() { return name; }
	String subtitle() { return subtitle; }
	String quote() { return quote; }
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
	int position() { return position; }
	PublicationStatus status() { return status; }
	Instant publishedFrom() { return publishedFrom; }
	Instant publishedUntil() { return publishedUntil; }
	long version() { return version; }
	Instant createdAt() { return createdAt; }
	Instant updatedAt() { return updatedAt; }
	UUID createdBy() { return createdBy; }
	UUID updatedBy() { return updatedBy; }
}
