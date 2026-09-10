package com.spacefit.identity.application.port;

import com.spacefit.identity.domain.user.NormalizedEmail;

/**
 * Porta (arquitetura hexagonal) que define o contrato para validação de
 * credenciais durante o processo de autenticação. A implementação de
 * infraestrutura deve comparar a senha em texto puro informada com o hash
 * armazenado para o e-mail correspondente, sem expor detalhes do algoritmo
 * de hashing à camada de aplicação.
 */
public interface AuthenticationPort {

	/**
	 * Verifica se a senha em texto puro informada corresponde às credenciais
	 * armazenadas para o e-mail informado.
	 *
	 * @param email       e-mail normalizado do usuário a ser autenticado
	 * @param rawPassword senha em texto puro informada para autenticação; a
	 *                    implementação não deve reter referência a este array
	 *                    além do necessário para a comparação
	 * @return {@code true} se as credenciais forem válidas, {@code false} caso contrário
	 */
	boolean authenticate(NormalizedEmail email, char[] rawPassword);
}
