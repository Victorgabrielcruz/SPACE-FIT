package com.spacefit.identity.infrastructure.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.DelegatingPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Map;

/**
 * Configuração responsável por expor o {@link PasswordEncoder} usado para hashing e verificação
 * de senhas no módulo Identity.
 *
 * <p>Utiliza {@link BCryptPasswordEncoder} com força ({@link #BCRYPT_STRENGTH}) 12, envolvido por
 * um {@link DelegatingPasswordEncoder} com o identificador de algoritmo {@code "bcrypt"}. Essa
 * abordagem, mesmo suportando apenas um algoritmo hoje, segue a recomendação do Spring Security de
 * prefixar os hashes armazenados (por exemplo, {@code {bcrypt}$2a$...}), permitindo uma futura
 * migração de algoritmo de hashing sem quebrar a verificação de senhas já persistidas.</p>
 */
@Configuration(proxyBeanMethods = false)
public class PasswordEncoderConfiguration {

	static final int BCRYPT_STRENGTH = 12;

	/**
	 * Expõe o {@link PasswordEncoder} padrão do módulo Identity, baseado em BCrypt com força 12.
	 *
	 * @return um {@link PasswordEncoder} delegante configurado com BCrypt como algoritmo padrão
	 */
	@Bean
	PasswordEncoder passwordEncoder() {
		PasswordEncoder bcrypt = new BCryptPasswordEncoder(BCRYPT_STRENGTH);
		return new DelegatingPasswordEncoder("bcrypt", Map.of("bcrypt", bcrypt));
	}
}
