package com.spacefit.identity.infrastructure.security;

import com.spacefit.identity.application.port.PasswordHashingPort;
import com.spacefit.identity.domain.user.PasswordHash;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.CharBuffer;
import java.util.Objects;

/**
 * Adaptador de infraestrutura que implementa a porta de saída {@link PasswordHashingPort} usando
 * o {@link PasswordEncoder} configurado (BCrypt) do Spring Security.
 *
 * <p>Isola o domínio e a aplicação do módulo Identity de qualquer dependência direta de uma
 * biblioteca de hashing de senhas, permitindo que o algoritmo seja trocado (via
 * {@link PasswordEncoderConfiguration}) sem impactar o restante do sistema.</p>
 */
@Component
final class PasswordHashingAdapter implements PasswordHashingPort {

	private final PasswordEncoder encoder;

	/**
	 * Cria o adaptador de hashing de senhas.
	 *
	 * @param encoder codificador de senhas usado para gerar o hash
	 */
	PasswordHashingAdapter(PasswordEncoder encoder) {
		this.encoder = encoder;
	}

	/**
	 * Gera o hash de uma senha em texto puro.
	 *
	 * @param rawPassword senha em texto puro a ser codificada; não pode ser {@code null}
	 * @return o {@link PasswordHash} resultante da codificação
	 * @throws NullPointerException se {@code rawPassword} for {@code null}
	 */
	@Override
	public PasswordHash encode(char[] rawPassword) {
		Objects.requireNonNull(rawPassword, "Raw password is required");
		return new PasswordHash(encoder.encode(CharBuffer.wrap(rawPassword)));
	}
}
