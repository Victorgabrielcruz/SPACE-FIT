package com.spacefit.identity.infrastructure.security;

import com.spacefit.identity.domain.user.PasswordHash;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordInfrastructureTest {

	@Test
	void encodesWithDelegatingBcryptAtStrengthTwelve() {
		PasswordEncoder encoder = new PasswordEncoderConfiguration().passwordEncoder();
		PasswordHash hash = new PasswordHashingAdapter(encoder).encode("correct horse battery staple".toCharArray());

		assertTrue(hash.value().matches("\\{bcrypt}\\$2[ayb]\\$12\\$.*"));
		assertTrue(encoder.matches("correct horse battery staple", hash.value()));
		assertFalse(encoder.matches("wrong password", hash.value()));
		assertFalse(hash.toString().contains(hash.value()));
	}
}
