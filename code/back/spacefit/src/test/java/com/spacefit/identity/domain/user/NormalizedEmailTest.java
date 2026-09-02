package com.spacefit.identity.domain.user;

import com.spacefit.identity.domain.DomainValidationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NormalizedEmailTest {

	@Test
	void normalizesEmailWithLocaleIndependentRules() {
		NormalizedEmail email = NormalizedEmail.of("  Maria.SILVA@Example.COM  ");

		assertEquals("maria.silva@example.com", email.value());
	}

	@Test
	void rejectsMalformedEmail() {
		assertThrows(DomainValidationException.class, () -> NormalizedEmail.of("not-an-email"));
		assertThrows(DomainValidationException.class, () -> NormalizedEmail.of("name @example.com"));
	}
}
