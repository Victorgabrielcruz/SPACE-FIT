package com.spacefit.customer.infrastructure.persistence;

import com.spacefit.customer.domain.customer.Customer;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "customer", schema = "customer")
class CustomerEntity {

	@Id
	private UUID id;

	@Column(name = "user_id", nullable = false, unique = true)
	private UUID userId;

	@Column(name = "full_name", nullable = false, length = 160)
	private String fullName;

	@Column(name = "phone", length = 16)
	private String phone;

	@Column(name = "active", nullable = false)
	private boolean active;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@Version
	@Column(name = "version", nullable = false)
	private long version;

	protected CustomerEntity() {
	}

	CustomerEntity(Customer customer) {
		this.id = customer.id();
		this.version = customer.version();
		apply(customer);
	}

	void apply(Customer customer) {
		this.userId = customer.userId();
		this.fullName = customer.fullName();
		this.phone = customer.phone() == null ? null : customer.phone().value();
		this.active = customer.active();
		this.createdAt = customer.createdAt();
		this.updatedAt = customer.updatedAt();
	}

	UUID id() { return id; }
	UUID userId() { return userId; }
	String fullName() { return fullName; }
	String phone() { return phone; }
	boolean active() { return active; }
	Instant createdAt() { return createdAt; }
	Instant updatedAt() { return updatedAt; }
	long version() { return version; }
}
