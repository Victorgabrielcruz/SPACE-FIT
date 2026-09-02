package com.spacefit.identity.infrastructure.persistence;

import com.spacefit.identity.domain.authorization.RoleCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "role", schema = "identity")
class RoleEntity {

	@Id
	private UUID id;

	@Enumerated(EnumType.STRING)
	@Column(name = "code", nullable = false, unique = true, length = 40)
	private RoleCode code;

	@Column(name = "description", nullable = false, length = 255)
	private String description;

	@Column(name = "active", nullable = false)
	private boolean active;

	@ManyToMany(fetch = FetchType.LAZY)
	@JoinTable(name = "role_permission", schema = "identity",
			joinColumns = @JoinColumn(name = "role_id"),
			inverseJoinColumns = @JoinColumn(name = "permission_id"))
	private Set<PermissionEntity> permissions = new LinkedHashSet<>();

	protected RoleEntity() {
	}

	UUID id() {
		return id;
	}

	RoleCode code() {
		return code;
	}

	String description() {
		return description;
	}

	boolean active() {
		return active;
	}

	Set<PermissionEntity> permissions() {
		return permissions;
	}

	@Override
	public boolean equals(Object other) {
		return this == other || other instanceof RoleEntity role && Objects.equals(id, role.id);
	}

	@Override
	public int hashCode() {
		return id == null ? 0 : id.hashCode();
	}
}
