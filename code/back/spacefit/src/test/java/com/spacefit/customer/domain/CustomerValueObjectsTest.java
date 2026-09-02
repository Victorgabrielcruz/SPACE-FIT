package com.spacefit.customer.domain;

import com.spacefit.customer.domain.address.BrazilianState;
import com.spacefit.customer.domain.address.PostalCode;
import com.spacefit.customer.domain.customer.PhoneNumber;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CustomerValueObjectsTest {

	@Test
	void normalizesPhoneWithoutInventingCountryCode() {
		assertEquals("11999999999", PhoneNumber.of("(11) 99999-9999").value());
		assertEquals("+5511999999999", PhoneNumber.of("+55 (11) 99999-9999").value());
	}

	@Test
	void rejectsInvalidPhoneCharactersAndLength() {
		assertThrows(DomainValidationException.class, () -> PhoneNumber.of("phone 11999999999"));
		assertThrows(DomainValidationException.class, () -> PhoneNumber.of("1234567"));
		assertThrows(DomainValidationException.class, () -> PhoneNumber.of("+12+34567890"));
	}

	@Test
	void normalizesAndFormatsBrazilianPostalCode() {
		PostalCode postalCode = PostalCode.of("01310-100");

		assertEquals("01310100", postalCode.value());
		assertEquals("01310-100", postalCode.formatted());
	}

	@Test
	void validatesPostalCodeFormatWithoutClaimingThatItExists() {
		assertEquals("99999999", PostalCode.of("99999-999").value());
		assertThrows(DomainValidationException.class, () -> PostalCode.of("0131-0100"));
		assertThrows(DomainValidationException.class, () -> PostalCode.of("01310-ABC"));
	}

	@Test
	void acceptsAllBrazilianFederativeUnitsCaseInsensitively() {
		assertEquals(27, BrazilianState.values().length);
		assertEquals(BrazilianState.SP, BrazilianState.from(" sp "));
		assertEquals(BrazilianState.DF, BrazilianState.from("DF"));
		assertThrows(DomainValidationException.class, () -> BrazilianState.from("XX"));
	}
}
