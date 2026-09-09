package com.spacefit.storefrontcontent.application.command;

import java.util.List;
import java.util.UUID;

public record UpdateHomeSectionsCommand(long expectedVersion, List<HomeSectionUpdate> sections,
		List<UUID> orderedSectionIds) {

	public UpdateHomeSectionsCommand {
		sections = sections == null ? null : List.copyOf(sections);
		orderedSectionIds = orderedSectionIds == null ? null : List.copyOf(orderedSectionIds);
	}
}
