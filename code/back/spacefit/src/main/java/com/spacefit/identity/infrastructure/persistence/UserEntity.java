package com.spacefit.identity.infrastructure.persistence;

import com.spacefit.identity.domain.user.User;
import com.spacefit.identity.domain.user.CustomerRegistrationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "app_user", schema = "identity")
class UserEntity {

	@Id
	private UUID id;

	@Column(name = "email", nullable = false, unique = true, length = 320)
	private String email;

	@Column(name = "password_hash", nullable = false, length = 255)
	private String passwordHash;

	@Column(name = "active", nullable = false)
	private boolean active;

	@Enumerated(EnumType.STRING)
	@Column(name = "customer_registration_status", nullable = false, length = 24)
	private CustomerRegistrationStatus customerRegistrationStatus;

	@Column(name = "customer_id")
	private UUID customerId;

	@Column(name = "failed_login_attempts", nullable = false)
	private int failedLoginAttempts;

	@Column(name = "locked_until")
	private Instant lockedUntil;

	@Column(name = "last_login_at")
	private Instant lastLoginAt;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@Version
	@Column(name = "version", nullable = false)
	private long version;

	@ManyToMany(fetch = FetchType.LAZY)
	@JoinTable(name = "user_role", schema = "identity",
			joinColumns = @JoinColumn(name = "user_id"),
			inverseJoinColumns = @JoinColumn(name = "role_id"))
	private Set<RoleEntity> roles = new LinkedHashSet<>();

	protected UserEntity() {
	}

	UserEntity(User user, Set<RoleEntity> roles) {
		this.id = user.id();
		this.version = user.version();
		apply(user, roles);
	}

	void apply(User user, Set<RoleEntity> roles) {
		this.email = user.email().value();
		this.passwordHash = user.passwordHash().value();
		this.active = user.active();
		this.customerRegistrationStatus = user.customerRegistrationStatus();
		this.customerId = user.customerId();
		this.failedLoginAttempts = user.failedLoginAttempts();
		this.lockedUntil = user.lockedUntil();
		this.lastLoginAt = user.lastLoginAt();
		this.createdAt = user.createdAt();
		this.updatedAt = user.updatedAt();
		this.roles.clear();
		this.roles.addAll(roles);
	}

	UUID id() { return id; }
	String email() { return email; }
	String passwordHash() { return passwordHash; }
	boolean active() { return active; }
	CustomerRegistrationStatus customerRegistrationStatus() { return customerRegistrationStatus; }
	UUID customerId() { return customerId; }
	int failedLoginAttempts() { return failedLoginAttempts; }
	Instant lockedUntil() { return lockedUntil; }
	Instant lastLoginAt() { return lastLoginAt; }
	Instant createdAt() { return createdAt; }
	Instant updatedAt() { return updatedAt; }
	long version() { return version; }
	Set<RoleEntity> roles() { return roles; }
}
