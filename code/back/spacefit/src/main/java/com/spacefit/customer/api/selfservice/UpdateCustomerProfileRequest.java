package com.spacefit.customer.api.selfservice;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateCustomerProfileRequest(
		@NotBlank @Size(min = 2, max = 160) String fullName,
		@Pattern(
				regexp = "^(?:[ \\t]*|(?=(?:\\D*\\d){8,15}\\D*$)\\+?[0-9() .-]+)$",
				message = "must contain between 8 and 15 digits in a valid phone format")
		String phone) {

	@JsonAnySetter
	public void rejectUnknownField(String field, Object value) {
		throw new IllegalArgumentException("Unknown customer profile field: " + field);
	}
}
