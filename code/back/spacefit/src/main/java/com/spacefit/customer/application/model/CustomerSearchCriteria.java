package com.spacefit.customer.application.model;

public record CustomerSearchCriteria(String name, Boolean active) {

	public CustomerSearchCriteria {
		name = name == null || name.isBlank() ? null : name.trim();
	}
}
