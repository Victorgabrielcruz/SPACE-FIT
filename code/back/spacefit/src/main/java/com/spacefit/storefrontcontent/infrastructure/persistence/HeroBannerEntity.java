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

/** Representa a entidade JPA interna {@code HeroBannerEntity}; não deve atravessar a fronteira da infraestrutura. */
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

	/** Inicializa o adapter com as dependências técnicas necessárias. */
	protected HeroBannerEntity() {}
	/** Inicializa o adapter com as dependências técnicas necessárias. */
	HeroBannerEntity(HeroBanner hero) {
		id = hero.id(); version = hero.version(); createdAt = hero.createdAt(); createdBy = hero.createdBy();
		apply(hero);
	}

	/** Copia para a entidade o estado atual do agregado de domínio. */
	void apply(HeroBanner hero) {
		internalName = hero.internalName(); eyebrow = hero.eyebrow(); title = hero.title();
		description = hero.description(); desktopMediaId = hero.desktopMediaId(); mobileMediaId = hero.mobileMediaId();
		imageAlt = hero.imageAlt(); decorativeImage = hero.decorativeImage(); focalX = hero.focalPoint().x();
		focalY = hero.focalPoint().y(); ContentLink link = hero.link(); linkType = link.type();
		linkTargetId = link.targetId(); internalPath = link.internalPath(); ctaLabel = link.ctaLabel();
		status = hero.status(); publishedFrom = hero.publishedFrom(); publishedUntil = hero.publishedUntil();
		priority = hero.priority(); updatedAt = hero.updatedAt(); updatedBy = hero.updatedBy();
	}

	/** Retorna o valor persistido de {@code id}. */
	UUID id() { return id; }
	/** Executa a operação técnica {@code internalName} conforme o contrato do adapter. */
	String internalName() { return internalName; }
	/** Executa a operação técnica {@code eyebrow} conforme o contrato do adapter. */
	String eyebrow() { return eyebrow; }
	/** Retorna o valor persistido de {@code title}. */
	String title() { return title; }
	/** Executa a operação técnica {@code description} conforme o contrato do adapter. */
	String description() { return description; }
	/** Executa a operação técnica {@code desktopMediaId} conforme o contrato do adapter. */
	UUID desktopMediaId() { return desktopMediaId; }
	/** Executa a operação técnica {@code mobileMediaId} conforme o contrato do adapter. */
	UUID mobileMediaId() { return mobileMediaId; }
	/** Executa a operação técnica {@code imageAlt} conforme o contrato do adapter. */
	String imageAlt() { return imageAlt; }
	/** Executa a operação técnica {@code decorativeImage} conforme o contrato do adapter. */
	boolean decorativeImage() { return decorativeImage; }
	/** Executa a operação técnica {@code focalX} conforme o contrato do adapter. */
	int focalX() { return focalX; }
	/** Executa a operação técnica {@code focalY} conforme o contrato do adapter. */
	int focalY() { return focalY; }
	/** Executa a operação técnica {@code linkType} conforme o contrato do adapter. */
	ContentLinkType linkType() { return linkType; }
	/** Executa a operação técnica {@code linkTargetId} conforme o contrato do adapter. */
	UUID linkTargetId() { return linkTargetId; }
	/** Executa a operação técnica {@code internalPath} conforme o contrato do adapter. */
	String internalPath() { return internalPath; }
	/** Executa a operação técnica {@code ctaLabel} conforme o contrato do adapter. */
	String ctaLabel() { return ctaLabel; }
	/** Executa a operação técnica {@code status} conforme o contrato do adapter. */
	PublicationStatus status() { return status; }
	/** Executa a operação técnica {@code publishedFrom} conforme o contrato do adapter. */
	Instant publishedFrom() { return publishedFrom; }
	/** Executa a operação técnica {@code publishedUntil} conforme o contrato do adapter. */
	Instant publishedUntil() { return publishedUntil; }
	/** Executa a operação técnica {@code priority} conforme o contrato do adapter. */
	int priority() { return priority; }
	/** Retorna o valor persistido de {@code version}. */
	long version() { return version; }
	/** Retorna o valor persistido de {@code createdAt}. */
	Instant createdAt() { return createdAt; }
	/** Retorna o valor persistido de {@code updatedAt}. */
	Instant updatedAt() { return updatedAt; }
	/** Retorna o valor persistido de {@code createdBy}. */
	UUID createdBy() { return createdBy; }
	/** Retorna o valor persistido de {@code updatedBy}. */
	UUID updatedBy() { return updatedBy; }
}
