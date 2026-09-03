package com.spacefit.identity.domain.user;

import com.spacefit.identity.domain.DomainValidationException;
import com.spacefit.identity.domain.authorization.PermissionCode;
import com.spacefit.identity.domain.authorization.Role;
import com.spacefit.identity.domain.authorization.RoleCode;

import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class User {

	private final UUID id;
	private NormalizedEmail email;
	private PasswordHash passwordHash;
	private boolean active;
	private CustomerRegistrationStatus customerRegistrationStatus;
	private UUID customerId;
	private int failedLoginAttempts;
	private Instant lockedUntil;
	private Instant lastLoginAt;
	private final Instant createdAt;
	private Instant updatedAt;
	private long version;
	private Set<Role> roles;

	private User(UUID id, NormalizedEmail email, PasswordHash passwordHash, boolean active,
			CustomerRegistrationStatus customerRegistrationStatus, UUID customerId,
			int failedLoginAttempts, Instant lockedUntil, Instant lastLoginAt, Instant createdAt,
			Instant updatedAt, long version, Set<Role> roles) {
		this.id = Objects.requireNonNull(id, "User id is required");
		this.email = Objects.requireNonNull(email, "User email is required");
		this.passwordHash = Objects.requireNonNull(passwordHash, "Password hash is required");
		this.active = active;
		this.customerRegistrationStatus = Objects.requireNonNull(customerRegistrationStatus,
				"Customer registration status is required");
		this.customerId = customerId;
		validateCustomerRegistrationState();
		if (failedLoginAttempts < 0) {
			throw new DomainValidationException("Failed login attempts cannot be negative");
		}
		this.failedLoginAttempts = failedLoginAttempts;
		this.lockedUntil = lockedUntil;
		this.lastLoginAt = lastLoginAt;
		this.createdAt = Objects.requireNonNull(createdAt, "Created timestamp is required");
		this.updatedAt = Objects.requireNonNull(updatedAt, "Updated timestamp is required");
		if (updatedAt.isBefore(createdAt)) {
			throw new DomainValidationException("Updated timestamp cannot precede creation");
		}
		if (version < 0) {
			throw new DomainValidationException("User version cannot be negative");
		}
		this.version = version;
		this.roles = validateRoles(roles);
	}

	public static User registerCustomer(UUID id, NormalizedEmail email, PasswordHash passwordHash,
			Role customerRole, Instant now) {
		Objects.requireNonNull(customerRole, "Customer role is required");
		if (customerRole.code() != RoleCode.CUSTOMER) {
			throw new DomainValidationException("Public registration requires the CUSTOMER role");
		}
		customerRole.requireActive();
		return new User(id, email, passwordHash, true, CustomerRegistrationStatus.ACTIVE, null,
				0, null, null, now, now, 0, Set.of(customerRole));
	}

	public static User registerCustomerPending(UUID id, NormalizedEmail email, PasswordHash passwordHash,
			Role customerRole, Instant now) {
		Objects.requireNonNull(customerRole, "Customer role is required");
		if (customerRole.code() != RoleCode.CUSTOMER) {
			throw new DomainValidationException("Public registration requires the CUSTOMER role");
		}
		customerRole.requireActive();
		return new User(id, email, passwordHash, false, CustomerRegistrationStatus.PENDING, null,
				0, null, null, now, now, 0, Set.of(customerRole));
	}

	public static User createManaged(UUID id, NormalizedEmail email, PasswordHash passwordHash,
			Set<Role> roles, Instant now) {
		return new User(id, email, passwordHash, true, CustomerRegistrationStatus.NOT_APPLICABLE, null,
				0, null, null, now, now, 0, roles);
	}

	public static User restore(UUID id, NormalizedEmail email, PasswordHash passwordHash, boolean active,
			int failedLoginAttempts, Instant lockedUntil, Instant lastLoginAt, Instant createdAt,
			Instant updatedAt, long version, Set<Role> roles) {
		CustomerRegistrationStatus status = roles.stream().anyMatch(role -> role.code() == RoleCode.CUSTOMER)
				? CustomerRegistrationStatus.ACTIVE : CustomerRegistrationStatus.NOT_APPLICABLE;
		return new User(id, email, passwordHash, active, status, null, failedLoginAttempts, lockedUntil,
				lastLoginAt, createdAt, updatedAt, version, roles);
	}

	public static User restore(UUID id, NormalizedEmail email, PasswordHash passwordHash, boolean active,
			CustomerRegistrationStatus customerRegistrationStatus, UUID customerId, int failedLoginAttempts,
			Instant lockedUntil, Instant lastLoginAt, Instant createdAt, Instant updatedAt, long version,
			Set<Role> roles) {
		return new User(id, email, passwordHash, active, customerRegistrationStatus, customerId,
				failedLoginAttempts, lockedUntil, lastLoginAt, createdAt, updatedAt, version, roles);
	}

	public void completeCustomerRegistration(UUID registeredCustomerId, Instant now) {
		Objects.requireNonNull(registeredCustomerId, "Customer id is required");
		if (customerRegistrationStatus == CustomerRegistrationStatus.ACTIVE) {
			if (!Objects.equals(customerId, registeredCustomerId)) {
				throw new DomainValidationException("Customer registration result conflicts with the active user");
			}
			return;
		}
		if (customerRegistrationStatus != CustomerRegistrationStatus.PENDING) {
			throw new DomainValidationException("Customer registration is not pending");
		}
		customerId = registeredCustomerId;
		customerRegistrationStatus = CustomerRegistrationStatus.ACTIVE;
		active = true;
		touch(now);
	}

	public void failCustomerRegistration(Instant now) {
		if (customerRegistrationStatus == CustomerRegistrationStatus.FAILED) {
			return;
		}
		if (customerRegistrationStatus != CustomerRegistrationStatus.PENDING) {
			throw new DomainValidationException("Customer registration is not pending");
		}
		customerRegistrationStatus = CustomerRegistrationStatus.FAILED;
		active = false;
		touch(now);
	}

	private void validateCustomerRegistrationState() {
		if (customerRegistrationStatus == CustomerRegistrationStatus.PENDING && active) {
			throw new DomainValidationException("Pending customer registration cannot be active");
		}
		if (customerRegistrationStatus == CustomerRegistrationStatus.FAILED && active) {
			throw new DomainValidationException("Failed customer registration cannot be active");
		}
		if (customerId != null && customerRegistrationStatus != CustomerRegistrationStatus.ACTIVE) {
			throw new DomainValidationException("Customer id requires an active customer registration");
		}
	}

	public void recordLoginFailure(Instant now, int maximumAttempts, Duration lockDuration) {
		requireActive();
		Objects.requireNonNull(now, "Current timestamp is required");
		if (maximumAttempts < 1) {
			throw new DomainValidationException("Maximum login attempts must be positive");
		}
		if (lockDuration == null || lockDuration.isZero() || lockDuration.isNegative()) {
			throw new DomainValidationException("Lock duration must be positive");
		}
		if (isLockedAt(now)) {
			throw new UserLockedException(lockedUntil);
		}
		if (lockedUntil != null && !now.isBefore(lockedUntil)) {
			failedLoginAttempts = 0;
			lockedUntil = null;
		}
		failedLoginAttempts++;
		if (failedLoginAttempts >= maximumAttempts) {
			lockedUntil = now.plus(lockDuration);
		}
		touch(now);
	}

	public void recordLoginSuccess(Instant now) {
		requireActive();
		Objects.requireNonNull(now, "Current timestamp is required");
		if (isLockedAt(now)) {
			throw new UserLockedException(lockedUntil);
		}
		failedLoginAttempts = 0;
		lockedUntil = null;
		lastLoginAt = now;
		touch(now);
	}

	public void activate(Instant now) {
		if (!active) {
			active = true;
			touch(now);
		}
	}

	public void deactivate(boolean anotherActiveOwnerExists, Instant now) {
		if (!active) {
			return;
		}
		protectLastOwner(anotherActiveOwnerExists, false);
		active = false;
		lockedUntil = null;
		touch(now);
	}

	public void replaceRoles(Set<Role> newRoles, boolean anotherActiveOwnerExists, Instant now) {
		Set<Role> validatedRoles = validateRoles(newRoles);
		boolean willRemainOwner = validatedRoles.stream().anyMatch(role -> role.code() == RoleCode.OWNER);
		protectLastOwner(anotherActiveOwnerExists, willRemainOwner);
		roles = validatedRoles;
		touch(now);
	}

	public void changePasswordHash(PasswordHash newPasswordHash, Instant now) {
		passwordHash = Objects.requireNonNull(newPasswordHash, "Password hash is required");
		touch(now);
	}

	public boolean isLockedAt(Instant now) {
		Objects.requireNonNull(now, "Current timestamp is required");
		return lockedUntil != null && now.isBefore(lockedUntil);
	}

	public boolean hasRole(RoleCode roleCode) {
		return roles.stream().anyMatch(role -> role.code() == roleCode);
	}

	public boolean hasPermission(PermissionCode permissionCode) {
		return active && roles.stream().anyMatch(role -> role.grants(permissionCode));
	}

	private void requireActive() {
		if (!active) {
			throw new UserInactiveException();
		}
	}

	private void protectLastOwner(boolean anotherActiveOwnerExists, boolean willRemainOwner) {
		if (active && hasRole(RoleCode.OWNER) && !willRemainOwner && !anotherActiveOwnerExists) {
			throw new LastOwnerException();
		}
	}

	private void touch(Instant now) {
		Objects.requireNonNull(now, "Current timestamp is required");
		if (now.isBefore(updatedAt)) {
			throw new DomainValidationException("Updated timestamp cannot move backwards");
		}
		updatedAt = now;
	}

	private static Set<Role> validateRoles(Set<Role> roles) {
		if (roles == null || roles.isEmpty()) {
			throw new DomainValidationException("User must have at least one role");
		}
		LinkedHashSet<Role> copy = new LinkedHashSet<>(roles);
		if (copy.contains(null)) {
			throw new DomainValidationException("User roles cannot contain null");
		}
		copy.forEach(Role::requireActive);
		return Collections.unmodifiableSet(copy);
	}

	public UUID id() { return id; }
	public NormalizedEmail email() { return email; }
	public PasswordHash passwordHash() { return passwordHash; }
	public boolean active() { return active; }
	public CustomerRegistrationStatus customerRegistrationStatus() { return customerRegistrationStatus; }
	public UUID customerId() { return customerId; }
	public int failedLoginAttempts() { return failedLoginAttempts; }
	public Instant lockedUntil() { return lockedUntil; }
	public Instant lastLoginAt() { return lastLoginAt; }
	public Instant createdAt() { return createdAt; }
	public Instant updatedAt() { return updatedAt; }
	public long version() { return version; }
	public Set<Role> roles() { return roles; }
}
