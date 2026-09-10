package com.spacefit.identity.application;

import com.spacefit.identity.IdentityQueryApi;
import com.spacefit.identity.IdentityUserStatus;
import com.spacefit.identity.application.port.UserRepository;
import com.spacefit.identity.domain.authorization.Permission;
import com.spacefit.identity.domain.authorization.Role;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Serviço de aplicação que implementa a API pública {@link IdentityQueryApi},
 * permitindo que outros módulos do monólito consultem o status de um usuário
 * (ativo/inativo, papéis e permissões) sem acessar diretamente o modelo de
 * domínio interno de {@code identity}.
 */
@Service
public class IdentityQueryService implements IdentityQueryApi {

	private final UserRepository users;

	/**
	 * Cria o serviço de consulta de identidade.
	 *
	 * @param users porta de persistência de usuários
	 */
	public IdentityQueryService(UserRepository users) {
		this.users = users;
	}

	/**
	 * Busca o status atual de um usuário pelo seu identificador, retornando
	 * informações públicas como situação de ativação, papéis e permissões
	 * concedidas.
	 *
	 * @param userId identificador do usuário a ser consultado; não pode ser {@code null}
	 * @return um {@link Optional} contendo o {@link IdentityUserStatus} do
	 *         usuário, ou vazio caso o usuário não exista
	 * @throws NullPointerException se {@code userId} for {@code null}
	 */
	@Override
	@Transactional(readOnly = true)
	public Optional<IdentityUserStatus> findUserStatus(UUID userId) {
		Objects.requireNonNull(userId, "User id is required");
		return users.findById(userId).map(user -> new IdentityUserStatus(
				user.id(), user.active(),
				user.roles().stream().map(Role::code).map(Enum::name).collect(Collectors.toUnmodifiableSet()),
				user.roles().stream().flatMap(role -> role.permissions().stream()).map(Permission::code)
						.map(Enum::name).collect(Collectors.toUnmodifiableSet())));
	}
}
