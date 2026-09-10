package com.spacefit.identity.infrastructure.persistence;

import com.spacefit.identity.application.port.RoleRepository;
import com.spacefit.identity.domain.authorization.Role;
import com.spacefit.identity.domain.authorization.RoleCode;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Adaptador de infraestrutura que implementa a porta de saída {@link RoleRepository} usando
 * Spring Data JPA.
 *
 * <p>Traduz operações de domínio sobre {@link Role} em consultas JPA executadas através de
 * {@link SpringDataRoleRepository}, delegando a conversão entre entidade e domínio a
 * {@link IdentityPersistenceMapper}. É um adaptador de infraestrutura na arquitetura hexagonal,
 * isolando a camada de aplicação de detalhes de persistência relacional.</p>
 */
@Repository
class RoleRepositoryAdapter implements RoleRepository {

	private final SpringDataRoleRepository roles;

	/**
	 * Cria o adaptador de persistência de roles.
	 *
	 * @param roles repositório Spring Data usado para acesso à tabela de roles
	 */
	RoleRepositoryAdapter(SpringDataRoleRepository roles) {
		this.roles = roles;
	}

	/**
	 * Busca uma role pelo seu código único.
	 *
	 * @param code código da role a ser buscada
	 * @return um {@link Optional} contendo a {@link Role} correspondente, ou
	 *         {@link Optional#empty()} caso não exista role com o código informado
	 */
	@Override
	@Transactional(readOnly = true)
	public Optional<Role> findByCode(RoleCode code) {
		return roles.findByCode(code).map(IdentityPersistenceMapper::toDomain);
	}

	/**
	 * Lista todas as roles cadastradas, ordenadas pelo código em ordem ascendente.
	 *
	 * @return a lista de todas as roles cadastradas no sistema
	 */
	@Override
	@Transactional(readOnly = true)
	public List<Role> findAll() {
		return roles.findAllByOrderByCodeAsc().stream().map(IdentityPersistenceMapper::toDomain).toList();
	}

	/**
	 * Busca todas as roles cujo código esteja contido no conjunto informado.
	 *
	 * @param codes conjunto de códigos de roles a serem buscadas
	 * @return o conjunto de roles correspondentes aos códigos informados
	 */
	@Override
	@Transactional(readOnly = true)
	public Set<Role> findAllByCode(Set<RoleCode> codes) {
		return roles.findAllByCodeIn(codes).stream().map(IdentityPersistenceMapper::toDomain)
				.collect(Collectors.toCollection(LinkedHashSet::new));
	}
}
