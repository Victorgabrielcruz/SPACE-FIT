package com.spacefit.storefrontcontent.api.admin;

import com.spacefit.storefrontcontent.application.command.MusaFitDraftCommand;
import com.spacefit.storefrontcontent.application.command.ReorderMusaFitCommand;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

/** Agrupa os contratos auxiliares usados pelos endpoints administrativos de Musa Fit. */
final class MusaFitRequests {
	/** Impede instanciação de uma classe que serve somente como agrupador de DTOs. */
	private MusaFitRequests() {}
}

/** Representa e valida os dados de entrada HTTP de {@code CreateMusaFitRequest}. */
record CreateMusaFitRequest(@NotBlank @Size(max = 120) String internalName,
		@NotBlank @Size(max = 120) String name, @Size(max = 160) String subtitle,
		@Size(max = 600) String quote, @NotNull UUID desktopMediaId, UUID mobileMediaId,
		@Size(max = 180) String imageAlt, boolean decorativeImage,
		@NotNull @Valid FocalPointRequest focalPoint, @NotNull @Valid ContentLinkRequest link,
		@Min(0) int position) {
	/** Converte o DTO validado no comando imutável consumido pela aplicação. */
	MusaFitDraftCommand toCommand() {
		return new MusaFitDraftCommand(internalName, name, subtitle, quote, desktopMediaId,
				mobileMediaId, imageAlt, decorativeImage, focalPoint.toDomain(), link.toDomain(), position);
	}
}

/** Representa e valida os dados de entrada HTTP de {@code UpdateMusaFitRequest}. */
record UpdateMusaFitRequest(@Min(0) long expectedVersion,
		@NotBlank @Size(max = 120) String internalName, @NotBlank @Size(max = 120) String name,
		@Size(max = 160) String subtitle, @Size(max = 600) String quote,
		@NotNull UUID desktopMediaId, UUID mobileMediaId, @Size(max = 180) String imageAlt,
		boolean decorativeImage, @NotNull @Valid FocalPointRequest focalPoint,
		@NotNull @Valid ContentLinkRequest link, @Min(0) int position) {
	/** Converte o DTO validado no comando imutável consumido pela aplicação. */
	MusaFitDraftCommand toCommand() {
		return new MusaFitDraftCommand(internalName, name, subtitle, quote, desktopMediaId,
				mobileMediaId, imageAlt, decorativeImage, focalPoint.toDomain(), link.toDomain(), position);
	}
}

/** Representa e valida os dados de entrada HTTP de {@code ReorderMusaFitRequest}. */
record ReorderMusaFitRequest(@NotEmpty List<@NotNull UUID> orderedIds) {
	/** Copia defensivamente a ordem recebida do cliente. */
	ReorderMusaFitRequest { orderedIds = orderedIds == null ? null : List.copyOf(orderedIds); }
	/** Converte o DTO validado no comando imutável consumido pela aplicação. */
	ReorderMusaFitCommand toCommand() { return new ReorderMusaFitCommand(orderedIds); }
}
