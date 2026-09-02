package com.spacefit.identity.api.auth;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterCustomerRequest(
		@NotBlank @Email @Size(max = 320) String email,
		@NotBlank @Size(min = 12, max = 64) String password,
		@NotBlank @Size(min = 2, max = 160) String fullName,
		@Pattern(regexp = "^$|^[0-9+() .-]{8,30}$", message = "must be a valid phone number") String phone) {

	@Override
	public String toString() {
		return "RegisterCustomerRequest[fields=[PROTECTED], password=[PROTECTED]]";
	}

	@JsonAnySetter
	public void rejectUnknownField(String field, Object value) {
		throw new IllegalArgumentException("Unknown registration field: " + field);
	}
}
