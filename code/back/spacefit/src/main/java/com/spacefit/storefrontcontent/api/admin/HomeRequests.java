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

final class HomeRequests { private HomeRequests() {} }

record UpdateHomeSectionRequest(@NotNull UUID sectionId, @Size(max = 120) String title,
		boolean enabled) {
	HomeSectionUpdate toCommand() { return new HomeSectionUpdate(sectionId, title, enabled); }
}

record UpdateHomeSectionsRequest(@Min(0) long expectedVersion,
		@NotEmpty List<@NotNull @Valid UpdateHomeSectionRequest> sections,
		@NotEmpty List<@NotNull UUID> orderedSectionIds) {
	UpdateHomeSectionsRequest {
		sections = sections == null ? null : List.copyOf(sections);
		orderedSectionIds = orderedSectionIds == null ? null : List.copyOf(orderedSectionIds);
	}
	UpdateHomeSectionsCommand toCommand() {
		return new UpdateHomeSectionsCommand(expectedVersion,
				sections.stream().map(UpdateHomeSectionRequest::toCommand).toList(), orderedSectionIds);
	}
}

record SetFeaturedCategoriesRequest(@Min(0) long expectedHomeVersion,
		@Size(max = 12) List<@NotNull UUID> categoryIds) {
	SetFeaturedCategoriesRequest { categoryIds = categoryIds == null ? null : List.copyOf(categoryIds); }
	SetFeaturedCategoriesCommand toCommand() {
		return new SetFeaturedCategoriesCommand(expectedHomeVersion, categoryIds);
	}
}
