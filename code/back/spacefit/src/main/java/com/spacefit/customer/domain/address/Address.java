package com.spacefit.customer.domain.address;

import com.spacefit.customer.AddressSnapshot;
import com.spacefit.customer.domain.DomainValidationException;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

public final class Address {

	private static final int LABEL_MAX_LENGTH = 60;
	private static final int RECIPIENT_MAX_LENGTH = 160;
	private static final int STREET_MAX_LENGTH = 160;
	private static final int NUMBER_MAX_LENGTH = 30;
	private static final int COMPLEMENT_MAX_LENGTH = 120;
	private static final int NEIGHBORHOOD_MAX_LENGTH = 100;
	private static final int CITY_MAX_LENGTH = 100;

	private final UUID id;
	private final UUID customerId;
	private String label;
	private String recipientName;
	private PostalCode postalCode;
	private String street;
	private String number;
	private String complement;
	private String neighborhood;
	private String city;
	private BrazilianState state;
	private final String country;
	private boolean primary;
	private final Instant createdAt;
	private Instant updatedAt;

	private Address(UUID id, UUID customerId, String label, String recipientName, PostalCode postalCode,
			String street, String number, String complement, String neighborhood, String city,
			BrazilianState state, String country, boolean primary, Instant createdAt, Instant updatedAt) {
		this.id = Objects.requireNonNull(id, "Address id is required");
		this.customerId = Objects.requireNonNull(customerId, "Address customer id is required");
		this.label = optionalText(label, LABEL_MAX_LENGTH, "Address label");
		this.recipientName = requiredText(recipientName, 2, RECIPIENT_MAX_LENGTH, "Recipient name");
		this.postalCode = Objects.requireNonNull(postalCode, "Postal code is required");
		this.street = requiredText(street, 2, STREET_MAX_LENGTH, "Street");
		this.number = requiredText(number, 1, NUMBER_MAX_LENGTH, "Address number");
		this.complement = optionalText(complement, COMPLEMENT_MAX_LENGTH, "Address complement");
		this.neighborhood = requiredText(neighborhood, 2, NEIGHBORHOOD_MAX_LENGTH, "Neighborhood");
		this.city = requiredText(city, 2, CITY_MAX_LENGTH, "City");
		this.state = Objects.requireNonNull(state, "Brazilian state is required");
		this.country = normalizeCountry(country);
		this.primary = primary;
		this.createdAt = Objects.requireNonNull(createdAt, "Address creation timestamp is required");
		this.updatedAt = Objects.requireNonNull(updatedAt, "Address update timestamp is required");
		if (updatedAt.isBefore(createdAt)) {
			throw new DomainValidationException("Address update timestamp cannot precede creation");
		}
	}

	public static Address create(UUID id, UUID customerId, String label, String recipientName,
			PostalCode postalCode, String street, String number, String complement, String neighborhood,
			String city, BrazilianState state, String country, Instant now) {
		return new Address(id, customerId, label, recipientName, postalCode, street, number, complement,
				neighborhood, city, state, country, false, now, now);
	}

	public static Address restore(UUID id, UUID customerId, String label, String recipientName,
			PostalCode postalCode, String street, String number, String complement, String neighborhood,
			String city, BrazilianState state, String country, boolean primary, Instant createdAt,
			Instant updatedAt) {
		return new Address(id, customerId, label, recipientName, postalCode, street, number, complement,
				neighborhood, city, state, country, primary, createdAt, updatedAt);
	}

	public void update(String label, String recipientName, PostalCode postalCode, String street,
			String number, String complement, String neighborhood, String city, BrazilianState state,
			String country, Instant now) {
		String normalizedLabel = optionalText(label, LABEL_MAX_LENGTH, "Address label");
		String normalizedRecipient = requiredText(recipientName, 2, RECIPIENT_MAX_LENGTH, "Recipient name");
		PostalCode normalizedPostalCode = Objects.requireNonNull(postalCode, "Postal code is required");
		String normalizedStreet = requiredText(street, 2, STREET_MAX_LENGTH, "Street");
		String normalizedNumber = requiredText(number, 1, NUMBER_MAX_LENGTH, "Address number");
		String normalizedComplement = optionalText(complement, COMPLEMENT_MAX_LENGTH, "Address complement");
		String normalizedNeighborhood = requiredText(neighborhood, 2, NEIGHBORHOOD_MAX_LENGTH, "Neighborhood");
		String normalizedCity = requiredText(city, 2, CITY_MAX_LENGTH, "City");
		BrazilianState normalizedState = Objects.requireNonNull(state, "Brazilian state is required");
		normalizeCountry(country);
		requireMutationTime(now);
		this.label = normalizedLabel;
		this.recipientName = normalizedRecipient;
		this.postalCode = normalizedPostalCode;
		this.street = normalizedStreet;
		this.number = normalizedNumber;
		this.complement = normalizedComplement;
		this.neighborhood = normalizedNeighborhood;
		this.city = normalizedCity;
		this.state = normalizedState;
		this.updatedAt = now;
	}

	public void markPrimary(Instant now) {
		if (!primary) {
			requireMutationTime(now);
			primary = true;
			updatedAt = now;
		}
	}

	public void clearPrimary(Instant now) {
		if (primary) {
			requireMutationTime(now);
			primary = false;
			updatedAt = now;
		}
	}

	public AddressSnapshot snapshot() {
		return new AddressSnapshot(id, recipientName, postalCode.value(), street, number, complement,
				neighborhood, city, state.name(), country);
	}

	private void requireMutationTime(Instant now) {
		Objects.requireNonNull(now, "Current timestamp is required");
		if (now.isBefore(updatedAt)) {
			throw new DomainValidationException("Address update timestamp cannot move backwards");
		}
	}

	private static String requiredText(String value, int minLength, int maxLength, String field) {
		if (value == null || value.isBlank()) {
			throw new DomainValidationException(field + " is required");
		}
		String normalized = value.trim();
		if (normalized.length() < minLength || normalized.length() > maxLength) {
			throw new DomainValidationException(field + " must contain between " + minLength
					+ " and " + maxLength + " characters");
		}
		return normalized;
	}

	private static String optionalText(String value, int maxLength, String field) {
		if (value == null || value.isBlank()) {
			return null;
		}
		String normalized = value.trim();
		if (normalized.length() > maxLength) {
			throw new DomainValidationException(field + " cannot exceed " + maxLength + " characters");
		}
		return normalized;
	}

	private static String normalizeCountry(String value) {
		if (value == null || !"BR".equals(value.trim().toUpperCase(Locale.ROOT))) {
			throw new DomainValidationException("Only country BR is supported");
		}
		return "BR";
	}

	public UUID id() { return id; }
	public UUID customerId() { return customerId; }
	public String label() { return label; }
	public String recipientName() { return recipientName; }
	public PostalCode postalCode() { return postalCode; }
	public String street() { return street; }
	public String number() { return number; }
	public String complement() { return complement; }
	public String neighborhood() { return neighborhood; }
	public String city() { return city; }
	public BrazilianState state() { return state; }
	public String country() { return country; }
	public boolean primary() { return primary; }
	public Instant createdAt() { return createdAt; }
	public Instant updatedAt() { return updatedAt; }
}
