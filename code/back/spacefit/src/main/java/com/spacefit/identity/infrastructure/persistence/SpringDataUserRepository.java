package com.spacefit.identity.infrastructure.persistence;

import com.spacefit.identity.domain.authorization.RoleCode;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Repositório técnico Spring Data JPA para a entidade {@link UserEntity}.
 *
 * <p>Fornece consultas específicas de usuários utilizadas por {@link UserRepositoryAdapter},
 * incluindo buscas por e-mail, carregamento de autoridades (roles/permissões) e bloqueio
 * pessimista de linhas para operações concorrentes sensíveis, como a proteção contra remoção do
 * último {@code OWNER} ativo do sistema (ver {@code LastOwnerException} no domínio). Todas as
 * consultas de leitura completa usam {@link EntityGraph} para evitar o problema de N+1 consultas
 * ao carregar roles e permissões associadas.</p>
 */
interface SpringDataUserRepository extends JpaRepository<UserEntity, UUID>, JpaSpecificationExecutor<UserEntity> {

	/**
	 * Busca um usuário pelo e-mail normalizado, carregando também suas roles e permissões.
	 *
	 * @param email e-mail normalizado do usuário
	 * @return um {@link Optional} contendo a entidade correspondente, ou vazio se não encontrada
	 */
	@EntityGraph(attributePaths = {"roles", "roles.permissions"})
	Optional<UserEntity> findByEmail(String email);

	/**
	 * Busca um usuário pelo identificador, carregando também suas roles e permissões, útil para
	 * cenários de autorização onde as autoridades completas do usuário são necessárias.
	 *
	 * @param id identificador único do usuário
	 * @return um {@link Optional} contendo a entidade correspondente, ou vazio se não encontrada
	 */
	@EntityGraph(attributePaths = {"roles", "roles.permissions"})
	@Query("select u from UserEntity u where u.id = :id")
	Optional<UserEntity> findWithAuthoritiesById(@Param("id") UUID id);

	/**
	 * Busca e bloqueia pessimisticamente (para escrita) todos os usuários ativos que possuam a
	 * role informada, carregando também suas roles e permissões.
	 *
	 * <p>Usado tipicamente para verificar invariantes que dependem de contagem de usuários com
	 * uma determinada role sob concorrência, como a regra de proteção do último OWNER ativo.</p>
	 *
	 * @param roleCode código da role usada como filtro
	 * @return a lista de usuários ativos com a role informada, bloqueados para escrita
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@EntityGraph(attributePaths = {"roles", "roles.permissions"})
	@Query("select distinct u from UserEntity u join u.roles r "
			+ "where u.active = true and r.code = :roleCode")
	List<UserEntity> lockActiveUsersByRole(@Param("roleCode") RoleCode roleCode);

	/**
	 * Igual a {@link #lockActiveUsersByRole(RoleCode)}, mas excluindo um usuário específico do
	 * resultado — tipicamente o próprio usuário que está sendo desativado ou tendo sua role
	 * removida, para verificar se restará ao menos outro usuário ativo com a role informada.
	 *
	 * @param roleCode código da role usada como filtro
	 * @param excludedUserId identificador do usuário a ser excluído do resultado
	 * @return a lista de usuários ativos com a role informada, exceto o usuário excluído,
	 *         bloqueados para escrita
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@EntityGraph(attributePaths = {"roles", "roles.permissions"})
	@Query("select distinct u from UserEntity u join u.roles r "
			+ "where u.active = true and r.code = :roleCode and u.id <> :excludedUserId")
	List<UserEntity> lockActiveUsersByRoleExcluding(@Param("roleCode") RoleCode roleCode,
			@Param("excludedUserId") UUID excludedUserId);
}
