package com.spacefit.identity.application.model;

import com.spacefit.identity.domain.DomainValidationException;
import com.spacefit.identity.domain.audit.AuditAction;

import java.time.Instant;
import java.util.UUID;

public record AuditSearchCriteria(UUID userId, AuditAction action, String resourceType,
		String resourceId, Instant from, Instant to) {

	public AuditSearchCriteria {
		resourceType = normalize(resourceType);
		resourceId = normalize(resourceId);
		if (from != null && to != null && from.isAfter(to)) {
			throw new DomainValidationException("Audit period start cannot be after its end");
		}
	}

	private static String normalize(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}
}
