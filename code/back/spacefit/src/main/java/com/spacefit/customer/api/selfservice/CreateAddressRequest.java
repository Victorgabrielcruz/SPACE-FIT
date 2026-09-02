package com.spacefit.customer.api.selfservice;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateAddressRequest(
		@Size(max = 60) String label,
		@NotBlank @Size(min = 2, max = 160) String recipientName,
		@NotBlank @Pattern(regexp = "^[0-9]{5}[ -]?[0-9]{3}$", message = "must be a valid 8-digit CEP") String postalCode,
		@NotBlank @Size(min = 2, max = 160) String street,
		@NotBlank @Size(max = 30) String number,
		@Size(max = 120) String complement,
		@NotBlank @Size(min = 2, max = 100) String neighborhood,
		@NotBlank @Size(min = 2, max = 100) String city,
		@NotBlank @Size(min = 2, max = 2) String state,
		@NotBlank @Pattern(regexp = "(?i)^BR$", message = "must be BR") String country,
		boolean primary) {

	@JsonAnySetter
	public void rejectUnknownField(String field, Object value) {
		throw new IllegalArgumentException("Unknown address field: " + field);
	}
}
