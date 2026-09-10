package com.spacefit.identity;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Representação imutável, somente leitura, do status de um usuário exposta por
 * {@link IdentityQueryApi} para consumo de outros módulos.
 *
 * <p>Este record é o DTO (Data Transfer Object) usado na fronteira pública do módulo Identity.
 * Ele não expõe entidades de domínio (como {@code User}) diretamente, apenas os dados mínimos
 * necessários para outros módulos tomarem decisões de autorização ou exibição, evitando
 * vazamento de detalhes internos de implementação.</p>
 *
 * @param userId identificador único do usuário; nunca {@code null}
 * @param active indica se o usuário está ativo no sistema
 * @param roles conjunto imutável com os códigos (nomes) das roles atribuídas ao usuário
 * @param permissions conjunto imutável com os códigos (nomes) das permissões efetivas do usuário
 */
public record IdentityUserStatus(UUID userId, boolean active, Set<String> roles, Set<String> permissions) {

	/**
	 * Construtor canônico compacto que valida e normaliza os argumentos.
	 *
	 * <p>Garante que {@code userId}, {@code roles} e {@code permissions} nunca sejam {@code null}
	 * e transforma os conjuntos recebidos em cópias imutáveis, protegendo o record contra
	 * mutações externas após a criação.</p>
	 *
	 * @throws NullPointerException se {@code userId}, {@code roles} ou {@code permissions} forem {@code null}
	 */
	public IdentityUserStatus {
		userId = Objects.requireNonNull(userId, "User id is required");
		roles = Set.copyOf(Objects.requireNonNull(roles, "Roles are required"));
		permissions = Set.copyOf(Objects.requireNonNull(permissions, "Permissions are required"));
	}
}
