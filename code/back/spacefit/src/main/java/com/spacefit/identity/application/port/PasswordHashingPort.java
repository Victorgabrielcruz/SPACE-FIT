package com.spacefit.identity.application.port;

import com.spacefit.identity.domain.user.PasswordHash;

/**
 * Porta (arquitetura hexagonal) que define o contrato para geração de hashes
 * seguros de senha. A implementação de infraestrutura é responsável por
 * escolher e aplicar o algoritmo de hashing (ex.: BCrypt, Argon2), mantendo
 * a camada de aplicação agnóstica quanto aos detalhes criptográficos.
 */
public interface PasswordHashingPort {

	/**
	 * Gera o hash seguro correspondente à senha em texto puro informada.
	 *
	 * @param rawPassword senha em texto puro a ser criptografada; a
	 *                    implementação não deve reter referência a este array
	 *                    além do necessário para o cálculo do hash
	 * @return o hash da senha, pronto para ser persistido
	 */
	PasswordHash encode(char[] rawPassword);
}
