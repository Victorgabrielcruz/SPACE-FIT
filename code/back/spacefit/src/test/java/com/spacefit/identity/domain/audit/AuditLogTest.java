package com.spacefit.identity.domain.audit;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AuditLogTest {

	@Test
	void recordsOnlyAllowlistedMetadataAsAnImmutableSnapshot() {
		Map<String, String> metadata = new HashMap<>();
		metadata.put("previousRoles", "CUSTOMER");
		metadata.put("newRoles", "OWNER");
		metadata.put("targetUserId", UUID.randomUUID().toString());

		AuditLog auditLog = audit(AuditAction.USER_ROLE_CHANGED, metadata);
		metadata.put("newRoles", "MANAGER");

		assertEquals("OWNER", auditLog.metadata().get("newRoles"));
		assertThrows(UnsupportedOperationException.class,
				() -> auditLog.metadata().put("newRoles", "CUSTOMER"));
	}

	@Test
	void rejectsMetadataOutsideTheActionAllowlist() {
		assertThrows(InvalidAuditMetadataException.class,
				() -> audit(AuditAction.USER_ROLE_CHANGED, Map.of("arbitrary", "value")));
	}

	@Test
	void rejectsSensitiveMetadataKeys() {
		assertThrows(InvalidAuditMetadataException.class,
				() -> audit(AuditAction.USER_ROLE_CHANGED, Map.of("password", "plaintext")));
	}

	@Test
	void rejectsOversizedMetadata() {
		assertThrows(InvalidAuditMetadataException.class,
				() -> audit(AuditAction.ORDER_MANUALLY_COMPLETED, Map.of("reason", "x".repeat(513))));
	}

	@Test
	void acceptsOnlyMinimalAllowlistedStorefrontMetadata() {
		AuditLog auditLog = audit(AuditAction.STOREFRONT_MEDIA_UPLOADED,
				Map.of("contentType", "image/png", "sizeBytes", "1024",
						"width", "1200", "height", "800"));

		assertEquals("image/png", auditLog.metadata().get("contentType"));
		assertThrows(InvalidAuditMetadataException.class,
				() -> audit(AuditAction.STOREFRONT_MEDIA_UPLOADED,
						Map.of("storageId", "private/object-key")));
	}

	private AuditLog audit(AuditAction action, Map<String, String> metadata) {
		return AuditLog.record(UUID.randomUUID(), UUID.randomUUID(), action, "USER",
				UUID.randomUUID().toString(), Instant.parse("2026-09-02T12:00:00Z"),
				UUID.randomUUID(), metadata);
	}
}
