package com.spacefit.storefrontcontent.api.admin;

import com.spacefit.storefrontcontent.application.command.HeroDraftCommand;
import com.spacefit.storefrontcontent.application.command.PublicationCommand;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

/** Agrupa os contratos auxiliares usados pelos endpoints administrativos de Hero. */
final class HeroRequests {
	/** Impede instanciação de uma classe que serve somente como agrupador de DTOs. */
	private HeroRequests() {}
}

/** Representa e valida os dados de entrada HTTP de {@code CreateHeroRequest}. */
record CreateHeroRequest(@NotBlank @Size(max = 120) String internalName,
		@Size(max = 60) String eyebrow, @NotBlank @Size(max = 160) String title,
		@Size(max = 500) String description, @NotNull UUID desktopMediaId, UUID mobileMediaId,
		@Size(max = 180) String imageAlt, boolean decorativeImage,
		@NotNull @Valid FocalPointRequest focalPoint, @NotNull @Valid ContentLinkRequest link,
		@Min(0) int priority) {
	/** Converte o DTO validado no comando imutável consumido pela aplicação. */
	HeroDraftCommand toCommand() {
		return new HeroDraftCommand(internalName, eyebrow, title, description, desktopMediaId,
				mobileMediaId, imageAlt, decorativeImage, focalPoint.toDomain(), link.toDomain(), priority);
	}
}

/** Representa e valida os dados de entrada HTTP de {@code UpdateHeroRequest}. */
record UpdateHeroRequest(@Min(0) long expectedVersion,
		@NotBlank @Size(max = 120) String internalName, @Size(max = 60) String eyebrow,
		@NotBlank @Size(max = 160) String title, @Size(max = 500) String description,
		@NotNull UUID desktopMediaId, UUID mobileMediaId, @Size(max = 180) String imageAlt,
		boolean decorativeImage, @NotNull @Valid FocalPointRequest focalPoint,
		@NotNull @Valid ContentLinkRequest link, @Min(0) int priority) {
	/** Converte o DTO validado no comando imutável consumido pela aplicação. */
	HeroDraftCommand toCommand() {
		return new HeroDraftCommand(internalName, eyebrow, title, description, desktopMediaId,
				mobileMediaId, imageAlt, decorativeImage, focalPoint.toDomain(), link.toDomain(), priority);
	}
}

/** Representa e valida os dados de entrada HTTP de {@code PublicationRequest}. */
record PublicationRequest(@Min(0) long expectedVersion, Instant publishedFrom, Instant publishedUntil) {
	/** Converte o DTO validado no comando imutável consumido pela aplicação. */
	PublicationCommand toCommand() { return new PublicationCommand(expectedVersion, publishedFrom, publishedUntil); }
}

/** Representa e valida os dados de entrada HTTP de {@code ExpectedVersionRequest}. */
record ExpectedVersionRequest(@Min(0) long expectedVersion) {}
