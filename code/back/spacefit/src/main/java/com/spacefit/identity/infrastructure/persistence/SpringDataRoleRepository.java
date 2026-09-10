package com.spacefit.identity.infrastructure.persistence;

import com.spacefit.identity.domain.authorization.RoleCode;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Repositório técnico Spring Data JPA para a entidade {@link RoleEntity}.
 *
 * <p>Fornece consultas específicas de roles utilizadas por {@link RoleRepositoryAdapter}. Todas
 * as consultas usam {@link EntityGraph} para carregar antecipadamente (eager fetch) a associação
 * {@code permissions}, evitando o problema de N+1 consultas ao acessar as permissões de cada role
 * retornada.</p>
 */
interface SpringDataRoleRepository extends JpaRepository<RoleEntity, UUID> {

	/**
	 * Busca uma role pelo seu código, carregando também suas permissões associadas.
	 *
	 * @param code código da role a ser buscada
	 * @return um {@link Optional} contendo a entidade correspondente, ou vazio se não encontrada
	 */
	@EntityGraph(attributePaths = "permissions")
	Optional<RoleEntity> findByCode(RoleCode code);

	/**
	 * Lista todas as roles cadastradas, ordenadas pelo código em ordem ascendente, carregando
	 * também suas permissões associadas.
	 *
	 * @return a lista de todas as entidades de role, ordenadas por código
	 */
	@EntityGraph(attributePaths = "permissions")
	List<RoleEntity> findAllByOrderByCodeAsc();

	/**
	 * Busca todas as roles cujo código esteja contido no conjunto informado, carregando também
	 * suas permissões associadas.
	 *
	 * @param codes conjunto de códigos de roles a serem buscadas
	 * @return a lista de entidades de role correspondentes aos códigos informados
	 */
	@EntityGraph(attributePaths = "permissions")
	List<RoleEntity> findAllByCodeIn(Set<RoleCode> codes);
}
