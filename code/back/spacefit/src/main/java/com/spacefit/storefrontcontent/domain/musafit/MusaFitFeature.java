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

/** Representa {@code MusaFitFeature} e concentra as regras de negócio relacionadas no módulo de conteúdo da vitrine. */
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

	/** Inicializa {@code MusaFitFeature} e valida as invariantes necessárias. */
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

	/** Cria uma nova instância válida para iniciar seu ciclo de vida. */
	public static MusaFitFeature create(UUID id, String internalName, String name, String subtitle,
			String quote, UUID desktopMediaId, UUID mobileMediaId, String imageAlt,
			boolean decorativeImage, FocalPoint focalPoint, ContentLink link, int position,
			UUID actorId, Instant now) {
		return new MusaFitFeature(id, internalName, name, subtitle, quote, desktopMediaId,
				mobileMediaId, imageAlt, decorativeImage, focalPoint, link, position,
				PublicationStatus.DRAFT, PublicationWindow.unbounded(), 0, now, now, actorId, actorId);
	}

	/** Reconstrói uma instância previamente persistida, reaplicando suas invariantes. */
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

	/** Atualiza o estado da entidade após validar as regras de mutação. */
	public void update(String internalName, String name, String subtitle, String quote,
			UUID desktopMediaId, UUID mobileMediaId, String imageAlt, boolean decorativeImage,
			FocalPoint focalPoint, ContentLink link, int position, UUID actorId, Instant now) {
		requireNotArchived();
		requireMutation(actorId, now);
		setEditorialContent(internalName, name, subtitle, quote, desktopMediaId, mobileMediaId,
				imageAlt, decorativeImage, focalPoint, link, position);
		touch(actorId, now);
	}

	/** Altera a posição do item preservando as invariantes de ordenação. */
	public void reorder(int position, UUID actorId, Instant now) {
		requireNotArchived();
		int candidate = requirePosition(position);
		if (candidate != this.position) {
			requireMutation(actorId, now);
			this.position = candidate;
			touch(actorId, now);
		}
	}

	/** Publica o conteúdo na janela informada, quando a transição de estado é válida. */
	public void publish(Instant publishedFrom, Instant publishedUntil, UUID actorId, Instant now) {
		if (status != PublicationStatus.DRAFT) {
			throw new ContentPublicationStateException("Only a draft Musa Fit feature can be published");
		}
		requireMutation(actorId, now);
		publicationWindow = new PublicationWindow(publishedFrom, publishedUntil);
		status = PublicationStatus.PUBLISHED;
		touch(actorId, now);
	}

	/** Arquiva o conteúdo e informa se ocorreu uma mudança efetiva de estado. */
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

	/** Retorna um item arquivado ao estado de rascunho em uma posição ativa livre. */
	public void unarchive(int position, UUID actorId, Instant now) {
		if (status != PublicationStatus.ARCHIVED) {
			throw new ContentPublicationStateException("Only an archived Musa Fit feature can be unarchived");
		}
		requireMutation(actorId, now);
		this.position = requirePosition(position);
		status = PublicationStatus.DRAFT;
		publicationWindow = PublicationWindow.unbounded();
		touch(actorId, now);
	}

	/** Indica se o conteúdo está efetivamente publicado no instante de referência. */
	public boolean effectivelyPublishedAt(Instant instant) {
		return status == PublicationStatus.PUBLISHED && publicationWindow.includes(instant);
	}

	/** Indica se o conteúdo está efetivamente publicado no instante de referência. */
	public boolean effectivelyPublished(Clock clock) {
		return status == PublicationStatus.PUBLISHED && publicationWindow.includes(clock);
	}

	/** Garante a pré-condição necessária para continuar a operação. */
	public void requireDeletable() {
		if (status == PublicationStatus.PUBLISHED) {
			throw new ContentPublicationStateException("A published Musa Fit feature must be archived before deletion");
		}
	}

	/** Seleciona e ordena os itens efetivamente públicos de maneira determinística. */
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

	/** Seleciona e ordena os itens efetivamente públicos de maneira determinística. */
	public static List<MusaFitFeature> publicOrder(Collection<MusaFitFeature> features, Clock clock, int limit) {
		return publicOrder(features,
				Objects.requireNonNull(clock, "Musa Fit selection clock is required").instant(), limit);
	}

	/** Valida as invariantes da operação e rejeita dados inconsistentes. */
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

	/** Valida e aplica os dados editoriais ao estado atual. */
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

	/** Valida as invariantes da operação e rejeita dados inconsistentes. */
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

	/** Garante a pré-condição necessária para continuar a operação. */
	private static int requirePosition(int position) {
		if (position < 0) {
			throw new DomainValidationException("Musa Fit position cannot be negative");
		}
		return position;
	}

	/** Garante a pré-condição necessária para continuar a operação. */
	private void requireNotArchived() {
		if (status == PublicationStatus.ARCHIVED) {
			throw new ContentPublicationStateException("An archived Musa Fit feature cannot be changed or reactivated");
		}
	}

	/** Garante a pré-condição necessária para continuar a operação. */
	private void requireMutation(UUID actorId, Instant now) {
		Objects.requireNonNull(actorId, "Musa Fit actor id is required");
		Objects.requireNonNull(now, "Current timestamp is required");
		if (now.isBefore(updatedAt)) {
			throw new DomainValidationException("Musa Fit update timestamp cannot move backwards");
		}
	}

	/** Executa a operação de domínio {@code touch} preservando as invariantes do agregado. */
	private void touch(UUID actorId, Instant now) {
		updatedBy = actorId;
		updatedAt = now;
	}

	/** Retorna o valor de {@code id}. */
	public UUID id() { return id; }
	/** Retorna o valor de {@code internalName}. */
	public String internalName() { return internalName; }
	/** Retorna o valor de {@code name}. */
	public String name() { return name; }
	/** Retorna o valor de {@code subtitle}. */
	public String subtitle() { return subtitle; }
	/** Retorna o valor de {@code quote}. */
	public String quote() { return quote; }
	/** Retorna o valor de {@code desktopMediaId}. */
	public UUID desktopMediaId() { return desktopMediaId; }
	/** Retorna o valor de {@code mobileMediaId}. */
	public UUID mobileMediaId() { return mobileMediaId; }
	/** Retorna a mídia mobile ou, quando ausente, a mídia desktop usada como fallback. */
	public UUID effectiveMobileMediaId() { return mobileMediaId == null ? desktopMediaId : mobileMediaId; }
	/** Retorna o valor de {@code imageAlt}. */
	public String imageAlt() { return imageAlt; }
	/** Retorna o valor de {@code decorativeImage}. */
	public boolean decorativeImage() { return decorativeImage; }
	/** Retorna o valor de {@code focalPoint}. */
	public FocalPoint focalPoint() { return focalPoint; }
	/** Retorna o valor de {@code link}. */
	public ContentLink link() { return link; }
	/** Retorna o valor de {@code position}. */
	public int position() { return position; }
	/** Retorna o valor de {@code status}. */
	public PublicationStatus status() { return status; }
	/** Publica o conteúdo na janela informada, quando a transição de estado é válida. */
	public Instant publishedFrom() { return publicationWindow.from(); }
	/** Publica o conteúdo na janela informada, quando a transição de estado é válida. */
	public Instant publishedUntil() { return publicationWindow.until(); }
	/** Retorna o valor de {@code version}. */
	public long version() { return version; }
	/** Retorna o instante de criação. */
	public Instant createdAt() { return createdAt; }
	/** Retorna o instante da última atualização. */
	public Instant updatedAt() { return updatedAt; }
	/** Cria uma nova instância válida para iniciar seu ciclo de vida. */
	public UUID createdBy() { return createdBy; }
	/** Retorna o ator responsável pela última atualização. */
	public UUID updatedBy() { return updatedBy; }
}
