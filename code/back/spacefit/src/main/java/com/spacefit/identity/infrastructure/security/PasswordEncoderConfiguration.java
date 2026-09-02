package com.spacefit.identity.infrastructure.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.DelegatingPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Map;

@Configuration(proxyBeanMethods = false)
public class PasswordEncoderConfiguration {

	static final int BCRYPT_STRENGTH = 12;

	@Bean
	PasswordEncoder passwordEncoder() {
		PasswordEncoder bcrypt = new BCryptPasswordEncoder(BCRYPT_STRENGTH);
		return new DelegatingPasswordEncoder("bcrypt", Map.of("bcrypt", bcrypt));
	}
}
