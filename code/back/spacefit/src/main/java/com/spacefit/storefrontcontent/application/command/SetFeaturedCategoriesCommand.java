package com.spacefit.storefrontcontent.application.command;

import java.util.List;
import java.util.UUID;

public record SetFeaturedCategoriesCommand(long expectedHomeVersion, List<UUID> categoryIds) {

	public SetFeaturedCategoriesCommand {
		categoryIds = categoryIds == null ? null : List.copyOf(categoryIds);
	}
}
