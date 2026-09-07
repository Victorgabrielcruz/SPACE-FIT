package com.spacefit.cart.api;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.constraints.Min;

public record UpdateCartItemRequest(@Min(1) int quantity) {

	@JsonAnySetter
	public void rejectUnknownField(String field, Object value) {
		throw new IllegalArgumentException("Unknown cart item field: " + field);
	}
}
