package com.spacefit.identity.infrastructure.persistence;

import com.spacefit.identity.domain.authorization.PermissionCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "permission", schema = "identity")
class PermissionEntity {

	@Id
	private UUID id;

	@Enumerated(EnumType.STRING)
	@Column(name = "code", nullable = false, unique = true, length = 80)
	private PermissionCode code;

	@Column(name = "description", nullable = false, length = 255)
	private String description;

	protected PermissionEntity() {
	}

	UUID id() {
		return id;
	}

	PermissionCode code() {
		return code;
	}

	String description() {
		return description;
	}

	@Override
	public boolean equals(Object other) {
		return this == other || other instanceof PermissionEntity permission && Objects.equals(id, permission.id);
	}

	@Override
	public int hashCode() {
		return id == null ? 0 : id.hashCode();
	}
}
