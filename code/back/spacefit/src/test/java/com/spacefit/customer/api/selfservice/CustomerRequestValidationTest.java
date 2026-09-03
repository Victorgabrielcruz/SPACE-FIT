package com.spacefit.customer.api.selfservice;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CustomerRequestValidationTest {

	private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

	@Test
	void validatesProfileNameAndNormalizedPhoneBoundaries() {
		assertFields(new UpdateCustomerProfileRequest("A", "--------"), "fullName", "phone");
		assertFields(new UpdateCustomerProfileRequest("Maria", "1234567"), "phone");
		assertFields(new UpdateCustomerProfileRequest("Maria", "1234567890123456"), "phone");
		assertFields(new UpdateCustomerProfileRequest(" ".repeat(2), null), "fullName");
		assertFields(new UpdateCustomerProfileRequest("M".repeat(161), null), "fullName");

		assertTrue(validator.validate(new UpdateCustomerProfileRequest(
				"Maria da Silva", "+55 (11) 99999-9999")).isEmpty());
		assertTrue(validator.validate(new UpdateCustomerProfileRequest("Maria da Silva", "   ")).isEmpty());
	}

	@Test
	void validatesEveryRequiredAddressFieldAndItsLimits() {
		assertFields(address("x".repeat(61), "Maria", "01310-100", "Rua A", "10", null,
				"Centro", "Sao Paulo", "SP", "BR"), "label");
		assertFields(address("Casa", "M", "01310-100", "R", "", "x".repeat(121),
				"C", "S", "SP", "BR"),
				"recipientName", "street", "number", "complement", "neighborhood", "city");
		assertFields(address("Casa", "Maria", "0131-0100", "Rua A", "10", null,
				"Centro", "Sao Paulo", "SP", "BR"), "postalCode");
	}

	@Test
	void appliesTheSameBrazilianRulesToAddressUpdates() {
		UpdateAddressRequest update = new UpdateAddressRequest("Casa", "Maria da Silva", "01310-100",
				"Avenida Paulista", "1000", null, "Bela Vista", "Sao Paulo", "XX", "US");

		assertFields(update, "state", "country");
	}

	@Test
	void acceptsAllFederativeUnitsButRejectsUnknownStateAndNonBrazilianCountry() {
		for (String state : "AC AL AP AM BA CE DF ES GO MA MT MS MG PA PB PR PE PI RJ RN RS RO RR SC SP SE TO"
				.split(" ")) {
			assertTrue(validator.validate(validAddress(state, "br")).isEmpty(), state);
		}

		assertFields(validAddress("XX", "BR"), "state");
		assertFields(validAddress("SP", "US"), "country");
	}

	@Test
	void validatesPostalCodeFormatWithoutPretendingToVerifyItsExistence() {
		assertTrue(validator.validate(validAddress("SP", "BR")).isEmpty());
		assertTrue(validator.validate(address("Casa", "Maria", "99999-999", "Rua A", "10", null,
				"Centro", "Sao Paulo", "SP", "BR")).isEmpty());
	}

	private CreateAddressRequest validAddress(String state, String country) {
		return address("Casa", "Maria da Silva", "01310-100", "Avenida Paulista", "1000",
				null, "Bela Vista", "Sao Paulo", state, country);
	}

	private CreateAddressRequest address(String label, String recipient, String postalCode, String street,
			String number, String complement, String neighborhood, String city, String state, String country) {
		return new CreateAddressRequest(label, recipient, postalCode, street, number, complement,
				neighborhood, city, state, country, false);
	}

	private void assertFields(Object request, String... expectedFields) {
		Set<String> fields = validator.validate(request).stream()
				.map(violation -> violation.getPropertyPath().toString())
				.collect(Collectors.toSet());
		assertEquals(Set.of(expectedFields), fields);
	}
}
