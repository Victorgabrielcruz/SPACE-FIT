package com.spacefit.customer.api.selfservice;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateCustomerProfileRequest(
		@NotBlank @Size(min = 2, max = 160) String fullName,
		@Pattern(regexp = "^$|^[0-9+() .-]{8,30}$", message = "must be a valid phone number") String phone) {

	@JsonAnySetter
	public void rejectUnknownField(String field, Object value) {
		throw new IllegalArgumentException("Unknown customer profile field: " + field);
	}
}
