package com.spacefit.storefrontcontent.application.command;

import java.util.List;
import java.util.UUID;

/** Transporta, de forma imutável, os dados de {@code UpdateHomeSectionsCommand} entre a API e a aplicação. */
public record UpdateHomeSectionsCommand(long expectedVersion, List<HomeSectionUpdate> sections,
		List<UUID> orderedSectionIds) {

	/** Valida e copia defensivamente a configuração completa das seções. */
	public UpdateHomeSectionsCommand {
		sections = sections == null ? null : List.copyOf(sections);
		orderedSectionIds = orderedSectionIds == null ? null : List.copyOf(orderedSectionIds);
	}
}
