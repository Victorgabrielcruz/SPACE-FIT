package com.spacefit.customer.domain.customer;

import com.spacefit.customer.AddressSnapshot;
import com.spacefit.customer.domain.DomainValidationException;
import com.spacefit.customer.domain.address.Address;
import com.spacefit.customer.domain.address.AddressNotFoundException;
import com.spacefit.customer.domain.address.AddressOwnershipException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class Customer {

	private final UUID id;
	private final UUID userId;
	private String fullName;
	private PhoneNumber phone;
	private boolean active;
	private final Instant createdAt;
	private Instant updatedAt;
	private long version;
	private final List<Address> addresses;

	private Customer(UUID id, UUID userId, String fullName, PhoneNumber phone, boolean active,
			Instant createdAt, Instant updatedAt, long version, List<Address> addresses) {
		this.id = Objects.requireNonNull(id, "Customer id is required");
		this.userId = Objects.requireNonNull(userId, "Customer user id is required");
		this.fullName = normalizeFullName(fullName);
		this.phone = phone;
		this.active = active;
		this.createdAt = Objects.requireNonNull(createdAt, "Customer creation timestamp is required");
		this.updatedAt = Objects.requireNonNull(updatedAt, "Customer update timestamp is required");
		if (updatedAt.isBefore(createdAt)) {
			throw new DomainValidationException("Customer update timestamp cannot precede creation");
		}
		if (version < 0) {
			throw new DomainValidationException("Customer version cannot be negative");
		}
		this.version = version;
		this.addresses = validateAddresses(addresses);
	}

	public static Customer create(UUID id, UUID userId, String fullName, PhoneNumber phone, Instant now) {
		return new Customer(id, userId, fullName, phone, true, now, now, 0, List.of());
	}

	public static Customer restore(UUID id, UUID userId, String fullName, PhoneNumber phone,
			boolean active, Instant createdAt, Instant updatedAt, long version, List<Address> addresses) {
		return new Customer(id, userId, fullName, phone, active, createdAt, updatedAt, version, addresses);
	}

	public void updateProfile(String fullName, PhoneNumber phone, Instant now) {
		String normalizedName = normalizeFullName(fullName);
		if (!this.fullName.equals(normalizedName) || !Objects.equals(this.phone, phone)) {
			requireMutationTime(now);
			this.fullName = normalizedName;
			this.phone = phone;
			this.updatedAt = now;
		}
	}

	public void activate(Instant now) {
		if (!active) {
			requireMutationTime(now);
			active = true;
			updatedAt = now;
		}
	}

	public void deactivate(Instant now) {
		if (active) {
			requireMutationTime(now);
			active = false;
			updatedAt = now;
		}
	}

	public void requireActiveForCheckout() {
		if (!active) {
			throw new InactiveCustomerException();
		}
	}

	public void addAddress(Address address, boolean makePrimary, Instant now) {
		Objects.requireNonNull(address, "Address is required");
		if (!id.equals(address.customerId())) {
			throw new AddressOwnershipException();
		}
		if (addresses.stream().anyMatch(existing -> existing.id().equals(address.id()))) {
			throw new DomainValidationException("Address id is already registered for the customer");
		}
		boolean promote = addresses.isEmpty() || makePrimary || address.primary();
		requireMutationTime(now);
		if (promote) {
			requireAddressMutationTimes(now, addresses);
			requireAddressMutationTimes(now, List.of(address));
		}
		if (promote) {
			addresses.forEach(existing -> existing.clearPrimary(now));
			address.markPrimary(now);
		}
		addresses.add(address);
		touch(now);
	}

	public void addAddress(Address address, Instant now) {
		addAddress(address, false, now);
	}

	public void setPrimaryAddress(UUID addressId, Instant now) {
		Address selected = address(addressId);
		if (selected.primary()) {
			return;
		}
		requireMutationTime(now);
		requireAddressMutationTimes(now, addresses);
		addresses.forEach(existing -> {
			if (!existing.id().equals(addressId)) {
				existing.clearPrimary(now);
			}
		});
		selected.markPrimary(now);
		touch(now);
	}

	public Address removeAddress(UUID addressId, Instant now) {
		Address removed = address(addressId);
		requireMutationTime(now);
		if (removed.primary() && addresses.size() > 1) {
			requireAddressMutationTimes(now, addresses);
		}
		addresses.remove(removed);
		if (removed.primary() && !addresses.isEmpty()) {
			addresses.stream()
					.min(Comparator.comparing(Address::createdAt).thenComparing(address -> address.id().toString()))
					.orElseThrow()
					.markPrimary(now);
		}
		touch(now);
		return removed;
	}

	public Address address(UUID addressId) {
		Objects.requireNonNull(addressId, "Address id is required");
		return addresses.stream().filter(address -> address.id().equals(addressId)).findFirst()
				.orElseThrow(() -> new AddressNotFoundException(addressId));
	}

	public AddressSnapshot addressSnapshotForCheckout(UUID addressId) {
		requireActiveForCheckout();
		return address(addressId).snapshot();
	}

	private ArrayList<Address> validateAddresses(List<Address> addresses) {
		if (addresses == null) {
			throw new DomainValidationException("Customer addresses are required");
		}
		ArrayList<Address> copy = new ArrayList<>(addresses);
		if (copy.contains(null)) {
			throw new DomainValidationException("Customer addresses cannot contain null");
		}
		Set<UUID> ids = new HashSet<>();
		for (Address address : copy) {
			if (!id.equals(address.customerId())) {
				throw new AddressOwnershipException();
			}
			if (!ids.add(address.id())) {
				throw new DomainValidationException("Customer cannot contain duplicate address ids");
			}
		}
		if (copy.stream().filter(Address::primary).count() > 1) {
			throw new DomainValidationException("Customer cannot have more than one primary address");
		}
		return copy;
	}

	private static String normalizeFullName(String value) {
		if (value == null || value.isBlank()) {
			throw new DomainValidationException("Customer full name is required");
		}
		String normalized = value.trim();
		if (normalized.length() < 2 || normalized.length() > 160) {
			throw new DomainValidationException("Customer full name must contain between 2 and 160 characters");
		}
		return normalized;
	}

	private void touch(Instant now) {
		requireMutationTime(now);
		updatedAt = now;
	}

	private void requireMutationTime(Instant now) {
		Objects.requireNonNull(now, "Current timestamp is required");
		if (now.isBefore(updatedAt)) {
			throw new DomainValidationException("Customer update timestamp cannot move backwards");
		}
	}

	private static void requireAddressMutationTimes(Instant now, List<Address> addresses) {
		for (Address address : addresses) {
			if (now.isBefore(address.updatedAt())) {
				throw new DomainValidationException("Address update timestamp cannot move backwards");
			}
		}
	}

	public UUID id() { return id; }
	public UUID userId() { return userId; }
	public String fullName() { return fullName; }
	public PhoneNumber phone() { return phone; }
	public boolean active() { return active; }
	public Instant createdAt() { return createdAt; }
	public Instant updatedAt() { return updatedAt; }
	public long version() { return version; }
	public List<Address> addresses() { return List.copyOf(addresses); }
}
