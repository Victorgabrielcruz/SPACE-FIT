package com.spacefit.identity.infrastructure.security;

import com.spacefit.identity.application.port.PasswordHashingPort;
import com.spacefit.identity.domain.user.PasswordHash;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.CharBuffer;
import java.util.Objects;

@Component
final class PasswordHashingAdapter implements PasswordHashingPort {

	private final PasswordEncoder encoder;

	PasswordHashingAdapter(PasswordEncoder encoder) {
		this.encoder = encoder;
	}

	@Override
	public PasswordHash encode(char[] rawPassword) {
		Objects.requireNonNull(rawPassword, "Raw password is required");
		return new PasswordHash(encoder.encode(CharBuffer.wrap(rawPassword)));
	}
}
