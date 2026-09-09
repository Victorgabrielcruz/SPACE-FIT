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

final class MusaFitRequests { private MusaFitRequests() {} }

record CreateMusaFitRequest(@NotBlank @Size(max = 120) String internalName,
		@NotBlank @Size(max = 120) String name, @Size(max = 160) String subtitle,
		@Size(max = 600) String quote, @NotNull UUID desktopMediaId, UUID mobileMediaId,
		@Size(max = 180) String imageAlt, boolean decorativeImage,
		@NotNull @Valid FocalPointRequest focalPoint, @NotNull @Valid ContentLinkRequest link,
		@Min(0) int position) {
	MusaFitDraftCommand toCommand() {
		return new MusaFitDraftCommand(internalName, name, subtitle, quote, desktopMediaId,
				mobileMediaId, imageAlt, decorativeImage, focalPoint.toDomain(), link.toDomain(), position);
	}
}

record UpdateMusaFitRequest(@Min(0) long expectedVersion,
		@NotBlank @Size(max = 120) String internalName, @NotBlank @Size(max = 120) String name,
		@Size(max = 160) String subtitle, @Size(max = 600) String quote,
		@NotNull UUID desktopMediaId, UUID mobileMediaId, @Size(max = 180) String imageAlt,
		boolean decorativeImage, @NotNull @Valid FocalPointRequest focalPoint,
		@NotNull @Valid ContentLinkRequest link, @Min(0) int position) {
	MusaFitDraftCommand toCommand() {
		return new MusaFitDraftCommand(internalName, name, subtitle, quote, desktopMediaId,
				mobileMediaId, imageAlt, decorativeImage, focalPoint.toDomain(), link.toDomain(), position);
	}
}

record ReorderMusaFitRequest(@NotEmpty List<@NotNull UUID> orderedIds) {
	ReorderMusaFitRequest { orderedIds = orderedIds == null ? null : List.copyOf(orderedIds); }
	ReorderMusaFitCommand toCommand() { return new ReorderMusaFitCommand(orderedIds); }
}
