package com.spacefit.identity.domain.audit;

import com.spacefit.identity.domain.DomainValidationException;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class AuditLog {

	private static final int MAX_RESOURCE_TYPE_LENGTH = 80;
	private static final int MAX_RESOURCE_ID_LENGTH = 160;
	private static final int MAX_METADATA_ENTRIES = 20;
	private static final int MAX_METADATA_VALUE_LENGTH = 512;
	private static final int MAX_METADATA_TOTAL_LENGTH = 4_096;
	private static final Set<String> FORBIDDEN_KEY_FRAGMENTS = Set.of(
			"password", "senha", "secret", "token", "cookie", "session", "pickupcode",
			"pickup_code", "authorization", "credential", "ciphertext", "encryptionkey", "encryption_key");

	private final UUID id;
	private final UUID userId;
	private final AuditAction action;
	private final String resourceType;
	private final String resourceId;
	private final Instant timestamp;
	private final UUID correlationId;
	private final Map<String, String> metadata;

	private AuditLog(UUID id, UUID userId, AuditAction action, String resourceType, String resourceId,
			Instant timestamp, UUID correlationId, Map<String, String> metadata) {
		this.id = Objects.requireNonNull(id, "Audit id is required");
		this.userId = userId;
		this.action = Objects.requireNonNull(action, "Audit action is required");
		this.resourceType = normalizeRequired(resourceType, MAX_RESOURCE_TYPE_LENGTH, "Resource type");
		this.resourceId = normalizeRequired(resourceId, MAX_RESOURCE_ID_LENGTH, "Resource id");
		this.timestamp = Objects.requireNonNull(timestamp, "Audit timestamp is required");
		this.correlationId = Objects.requireNonNull(correlationId, "Correlation id is required");
		this.metadata = validateMetadata(action, metadata);
	}

	public static AuditLog record(UUID id, UUID userId, AuditAction action, String resourceType,
			String resourceId, Instant timestamp, UUID correlationId, Map<String, String> metadata) {
		return new AuditLog(id, userId, action, resourceType, resourceId, timestamp, correlationId, metadata);
	}

	private static String normalizeRequired(String value, int maximumLength, String fieldName) {
		if (value == null || value.isBlank()) {
			throw new DomainValidationException(fieldName + " is required");
		}
		String normalized = value.trim();
		if (normalized.length() > maximumLength) {
			throw new DomainValidationException(fieldName + " exceeds " + maximumLength + " characters");
		}
		return normalized;
	}

	private static Map<String, String> validateMetadata(AuditAction action, Map<String, String> metadata) {
		if (metadata == null || metadata.isEmpty()) {
			return Map.of();
		}
		if (metadata.size() > MAX_METADATA_ENTRIES) {
			throw new InvalidAuditMetadataException("Audit metadata exceeds 20 entries");
		}
		LinkedHashMap<String, String> validated = new LinkedHashMap<>();
		int totalLength = 0;
		for (Map.Entry<String, String> entry : metadata.entrySet()) {
			String key = normalizeMetadataKey(entry.getKey());
			String value = normalizeMetadataValue(entry.getValue());
			if (!action.allowedMetadataKeys().contains(key)) {
				throw new InvalidAuditMetadataException("Metadata key is not allowed for " + action + ": " + key);
			}
			totalLength += key.length() + value.length();
			if (totalLength > MAX_METADATA_TOTAL_LENGTH) {
				throw new InvalidAuditMetadataException("Audit metadata exceeds 4096 characters");
			}
			validated.put(key, value);
		}
		return Collections.unmodifiableMap(validated);
	}

	private static String normalizeMetadataKey(String key) {
		if (key == null || key.isBlank()) {
			throw new InvalidAuditMetadataException("Audit metadata key is required");
		}
		String normalized = key.trim();
		String lowerCaseKey = normalized.toLowerCase(Locale.ROOT);
		if (FORBIDDEN_KEY_FRAGMENTS.stream().anyMatch(lowerCaseKey::contains)) {
			throw new InvalidAuditMetadataException("Sensitive metadata key is forbidden: " + normalized);
		}
		return normalized;
	}

	private static String normalizeMetadataValue(String value) {
		if (value == null) {
			throw new InvalidAuditMetadataException("Audit metadata value cannot be null");
		}
		String normalized = value.trim();
		if (normalized.length() > MAX_METADATA_VALUE_LENGTH) {
			throw new InvalidAuditMetadataException("Audit metadata value exceeds 512 characters");
		}
		return normalized;
	}

	public UUID id() { return id; }
	public UUID userId() { return userId; }
	public AuditAction action() { return action; }
	public String resourceType() { return resourceType; }
	public String resourceId() { return resourceId; }
	public Instant timestamp() { return timestamp; }
	public UUID correlationId() { return correlationId; }
	public Map<String, String> metadata() { return metadata; }
}
