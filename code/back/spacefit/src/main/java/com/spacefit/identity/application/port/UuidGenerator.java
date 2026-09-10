package com.spacefit.identity.application.port;

import java.util.UUID;

/**
 * Porta (arquitetura hexagonal) que define o contrato para geração de
 * identificadores únicos universais (UUID). A implementação de
 * infraestrutura pode utilizar geração aleatória (ex.: UUID v4) ou qualquer
 * outra estratégia, mantendo a camada de aplicação independente do mecanismo
 * concreto de geração — o que também facilita substituição por geradores
 * determinísticos em testes.
 */
@FunctionalInterface
public interface UuidGenerator {

	/**
	 * Gera um novo identificador único.
	 *
	 * @return um novo {@link UUID}
	 */
	UUID generate();
}
