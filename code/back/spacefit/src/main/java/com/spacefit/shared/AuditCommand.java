package com.spacefit.shared;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public record AuditCommand(UUID actorId, String action, String resourceType, String resourceId,
		UUID correlationId, Map<String, String> metadata) {

	public AuditCommand {
		action = requireText(action, "Audit action is required");
		resourceType = requireText(resourceType, "Resource type is required");
		resourceId = requireText(resourceId, "Resource id is required");
		correlationId = Objects.requireNonNull(correlationId, "Correlation id is required");
		metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
	}

	private static String requireText(String value, String message) {
		if (value == null || value.isBlank()) {
			throw new IllegalArgumentException(message);
		}
		return value.trim();
	}
}
