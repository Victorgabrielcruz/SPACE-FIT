package com.spacefit.identity.infrastructure.persistence;

import com.spacefit.identity.application.model.PageRequest;
import com.spacefit.identity.application.model.PageResult;
import com.spacefit.identity.application.model.UserSearchCriteria;
import com.spacefit.identity.application.port.UserRepository;
import com.spacefit.identity.domain.authorization.RoleCode;
import com.spacefit.identity.domain.user.NormalizedEmail;
import com.spacefit.identity.domain.user.User;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.JoinType;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Adaptador de infraestrutura que implementa a porta de saída {@link UserRepository} usando
 * Spring Data JPA.
 *
 * <p>Traduz operações de domínio sobre {@link User} em consultas e comandos JPA executados
 * através de {@link SpringDataUserRepository} e {@link SpringDataRoleRepository}, delegando a
 * conversão entre entidade e domínio a {@link IdentityPersistenceMapper}. Implementa também
 * regras de infraestrutura necessárias para sustentar invariantes do domínio sob concorrência,
 * como controle de concorrência otimista (via {@code version}) e um lock consultivo
 * (advisory lock) do PostgreSQL para serializar operações que verificam a existência de outro
 * OWNER ativo, protegendo a invariante de que o sistema nunca fique sem administrador.</p>
 */
@Repository
class UserRepositoryAdapter implements UserRepository {

	private final SpringDataUserRepository users;
	private final SpringDataRoleRepository roles;
	private final EntityManager entityManager;

	/**
	 * Cria o adaptador de persistência de usuários.
	 *
	 * @param users repositório Spring Data usado para acesso à tabela de usuários
	 * @param roles repositório Spring Data usado para resolver as roles persistidas do usuário
	 * @param entityManager gerenciador de entidades JPA usado para executar a query nativa de
	 *        lock consultivo
	 */
	UserRepositoryAdapter(SpringDataUserRepository users, SpringDataRoleRepository roles, EntityManager entityManager) {
		this.users = users;
		this.roles = roles;
		this.entityManager = entityManager;
	}

	/**
	 * Busca um usuário pelo e-mail normalizado.
	 *
	 * @param email e-mail normalizado do usuário a ser buscado
	 * @return um {@link Optional} contendo o {@link User} correspondente, ou vazio se não
	 *         encontrado
	 */
	@Override
	@Transactional(readOnly = true)
	public Optional<User> findByEmail(NormalizedEmail email) {
		return users.findByEmail(email.value()).map(IdentityPersistenceMapper::toDomain);
	}

	/**
	 * Busca um usuário pelo identificador, carregando também suas roles e permissões.
	 *
	 * @param userId identificador único do usuário a ser buscado
	 * @return um {@link Optional} contendo o {@link User} correspondente, ou vazio se não
	 *         encontrado
	 */
	@Override
	@Transactional(readOnly = true)
	public Optional<User> findById(UUID userId) {
		return users.findWithAuthoritiesById(userId).map(IdentityPersistenceMapper::toDomain);
	}

	/**
	 * Persiste (insere ou atualiza) um agregado de domínio {@link User}, resolvendo suas roles
	 * para as entidades já persistidas correspondentes.
	 *
	 * <p>Antes de salvar, valida que todas as roles do usuário existem no banco de dados. Ao
	 * atualizar um usuário existente, verifica a versão para controle de concorrência otimista,
	 * lançando exceção caso o registro tenha sido modificado concorrentemente por outra
	 * transação.</p>
	 *
	 * @param user agregado de domínio a ser persistido
	 * @return o agregado de domínio persistido, reconstruído a partir da entidade salva
	 * @throws IllegalStateException se o usuário possuir roles desconhecidas (não persistidas)
	 * @throws OptimisticLockingFailureException se o usuário tiver sido modificado
	 *         concorrentemente por outra transação
	 */
	@Override
	@Transactional
	public User save(User user) {
		Set<RoleEntity> persistedRoles = new LinkedHashSet<>(roles.findAllByCodeIn(
				user.roles().stream().map(role -> role.code()).collect(Collectors.toSet())));
		if (persistedRoles.size() != user.roles().size()) {
			throw new IllegalStateException("Cannot persist a user with unknown roles");
		}
		UserEntity entity = users.findWithAuthoritiesById(user.id()).map(existing -> {
			if (existing.version() != user.version()) {
				throw new OptimisticLockingFailureException("User was concurrently modified: " + user.id());
			}
			existing.apply(user, persistedRoles);
			return existing;
		}).orElseGet(() -> new UserEntity(user, persistedRoles));
		return IdentityPersistenceMapper.toDomain(users.saveAndFlush(entity));
	}

	/**
	 * Busca usuários de forma paginada, aplicando filtros opcionais combinados por conjunção
	 * (AND) sobre e-mail (busca parcial, case-insensitive), status ativo e role associada.
	 *
	 * @param criteria critérios de filtro para a busca de usuários
	 * @param pageRequest parâmetros de paginação (página e tamanho)
	 * @return uma página de resultados contendo os usuários convertidos para o domínio,
	 *         juntamente com os metadados de paginação, ordenados por data de criação decrescente
	 */
	@Override
	@Transactional(readOnly = true)
	public PageResult<User> search(UserSearchCriteria criteria, PageRequest pageRequest) {
		Specification<UserEntity> specification = (root, query, builder) -> builder.conjunction();
		if (criteria.email() != null) {
			specification = specification.and((root, query, builder) ->
					builder.like(builder.lower(root.get("email")), "%" + criteria.email() + "%"));
		}
		if (criteria.active() != null) {
			specification = specification.and((root, query, builder) ->
					builder.equal(root.get("active"), criteria.active()));
		}
		if (criteria.role() != null) {
			specification = specification.and((root, query, builder) -> {
				query.distinct(true);
				return builder.equal(root.join("roles", JoinType.INNER).get("code"), criteria.role());
			});
		}
		org.springframework.data.domain.PageRequest springPage = org.springframework.data.domain.PageRequest.of(
				pageRequest.page(), pageRequest.size(), Sort.by(Sort.Direction.DESC, "createdAt"));
		Page<UserEntity> result = users.findAll(specification, springPage);
		return new PageResult<>(result.getContent().stream().map(IdentityPersistenceMapper::toDomain).toList(),
				result.getNumber(), result.getSize(), result.getTotalElements());
	}

	/**
	 * Verifica se existe ao menos um usuário ativo com a role {@code OWNER}, sob proteção de um
	 * lock consultivo do PostgreSQL para evitar condições de corrida com outras transações que
	 * também alterem o ciclo de vida de OWNERs.
	 *
	 * @return {@code true} se existir ao menos um OWNER ativo
	 */
	@Override
	@Transactional
	public boolean existsActiveOwner() {
		lockOwnerLifecycle();
		return !users.lockActiveUsersByRole(RoleCode.OWNER).isEmpty();
	}

	/**
	 * Verifica se existe ao menos um outro usuário ativo (diferente do informado) com a role
	 * {@code OWNER}, sob proteção de um lock consultivo do PostgreSQL, usado para validar se um
	 * determinado usuário pode ser desativado ou ter sua role OWNER removida sem deixar o sistema
	 * sem administrador.
	 *
	 * @param excludedUserId identificador do usuário a ser excluído da verificação
	 * @return {@code true} se existir ao menos um outro OWNER ativo além de
	 *         {@code excludedUserId}
	 */
	@Override
	@Transactional
	public boolean existsAnotherActiveOwner(UUID excludedUserId) {
		lockOwnerLifecycle();
		return !users.lockActiveUsersByRoleExcluding(RoleCode.OWNER, excludedUserId).isEmpty();
	}

	/**
	 * Adquire um lock consultivo transacional do PostgreSQL específico para o ciclo de vida de
	 * OWNERs, serializando transações concorrentes que verificam ou alteram a existência de
	 * usuários OWNER ativos e evitando condições de corrida que poderiam deixar o sistema sem
	 * nenhum administrador ativo.
	 */
	private void lockOwnerLifecycle() {
		entityManager.createNativeQuery(
				"select pg_advisory_xact_lock(hashtext('spacefit.identity.owner-lifecycle'))")
				.getSingleResult();
	}
}
