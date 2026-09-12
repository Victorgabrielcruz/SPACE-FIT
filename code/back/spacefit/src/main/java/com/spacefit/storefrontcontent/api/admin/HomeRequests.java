package com.spacefit.storefrontcontent.api.admin;

import com.spacefit.storefrontcontent.application.command.HomeSectionUpdate;
import com.spacefit.storefrontcontent.application.command.SetFeaturedCategoriesCommand;
import com.spacefit.storefrontcontent.application.command.UpdateHomeSectionsCommand;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

/** Agrupa os contratos auxiliares usados pelos endpoints administrativos da home. */
final class HomeRequests {
	/** Impede instanciação de uma classe que serve somente como agrupador de DTOs. */
	private HomeRequests() {}
}

/** Representa e valida os dados de entrada HTTP de {@code UpdateHomeSectionRequest}. */
record UpdateHomeSectionRequest(@NotNull UUID sectionId, @Size(max = 120) String title,
		boolean enabled) {
	/** Converte o DTO validado no comando imutável consumido pela aplicação. */
	HomeSectionUpdate toCommand() { return new HomeSectionUpdate(sectionId, title, enabled); }
}

/** Representa e valida os dados de entrada HTTP de {@code UpdateHomeSectionsRequest}. */
record UpdateHomeSectionsRequest(@Min(0) long expectedVersion,
		@NotEmpty List<@NotNull @Valid UpdateHomeSectionRequest> sections,
		@NotEmpty List<@NotNull UUID> orderedSectionIds) {
	/** Copia defensivamente as listas que formam a configuração completa da home. */
	UpdateHomeSectionsRequest {
		sections = sections == null ? null : List.copyOf(sections);
		orderedSectionIds = orderedSectionIds == null ? null : List.copyOf(orderedSectionIds);
	}
	/** Converte o DTO validado no comando imutável consumido pela aplicação. */
	UpdateHomeSectionsCommand toCommand() {
		return new UpdateHomeSectionsCommand(expectedVersion,
				sections.stream().map(UpdateHomeSectionRequest::toCommand).toList(), orderedSectionIds);
	}
}

/** Representa e valida os dados de entrada HTTP de {@code SetFeaturedCategoriesRequest}. */
record SetFeaturedCategoriesRequest(@Min(0) long expectedHomeVersion,
		@Size(max = 12) List<@NotNull UUID> categoryIds) {
	/** Copia defensivamente a seleção ordenada de categorias. */
	SetFeaturedCategoriesRequest { categoryIds = categoryIds == null ? null : List.copyOf(categoryIds); }
	/** Converte o DTO validado no comando imutável consumido pela aplicação. */
	SetFeaturedCategoriesCommand toCommand() {
		return new SetFeaturedCategoriesCommand(expectedHomeVersion, categoryIds);
	}
}
