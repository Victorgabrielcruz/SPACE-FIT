package com.spacefit.storefrontcontent.application.command;

import java.util.List;
import java.util.UUID;

public record ReorderMusaFitCommand(List<UUID> orderedIds) {

	public ReorderMusaFitCommand {
		orderedIds = orderedIds == null ? null : List.copyOf(orderedIds);
	}
}
