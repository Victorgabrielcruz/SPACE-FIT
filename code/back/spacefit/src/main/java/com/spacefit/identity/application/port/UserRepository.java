package com.spacefit.identity.application.port;

import com.spacefit.identity.application.model.PageRequest;
import com.spacefit.identity.application.model.PageResult;
import com.spacefit.identity.application.model.UserSearchCriteria;
import com.spacefit.identity.domain.user.NormalizedEmail;
import com.spacefit.identity.domain.user.User;

import java.util.Optional;
import java.util.UUID;

/**
 * Porta (arquitetura hexagonal) que define o contrato de persistência para
 * usuários do sistema. A implementação de infraestrutura deve fornecer
 * operações de consulta (por e-mail, por id, busca paginada) e persistência,
 * além de verificações específicas sobre a existência de usuários com o
 * papel OWNER ativo, usadas para proteger a regra de negócio de sempre haver
 * ao menos um owner ativo no sistema.
 */
public interface UserRepository {

	/**
	 * Busca um usuário pelo seu e-mail normalizado.
	 *
	 * @param email e-mail normalizado a ser buscado
	 * @return um {@link Optional} contendo o usuário encontrado, ou vazio caso não exista
	 */
	Optional<User> findByEmail(NormalizedEmail email);

	/**
	 * Busca um usuário pelo seu identificador único.
	 *
	 * @param userId identificador do usuário a ser buscado
	 * @return um {@link Optional} contendo o usuário encontrado, ou vazio caso não exista
	 */
	Optional<User> findById(UUID userId);

	/**
	 * Persiste (cria ou atualiza) um usuário.
	 *
	 * @param user entidade de domínio representando o usuário a ser salvo
	 * @return a entidade persistida (pode incluir campos gerados/atualizados
	 *         pela infraestrutura, como a versão de concorrência)
	 */
	User save(User user);

	/**
	 * Busca usuários de forma paginada, aplicando os critérios de filtro informados.
	 *
	 * @param criteria    critérios de filtragem dos usuários
	 * @param pageRequest parâmetros de paginação (página e tamanho)
	 * @return página de resultados contendo os usuários que atendem aos critérios informados
	 */
	PageResult<User> search(UserSearchCriteria criteria, PageRequest pageRequest);

	/**
	 * Verifica se existe pelo menos um usuário ativo com o papel OWNER no sistema.
	 *
	 * @return {@code true} se existir ao menos um owner ativo, {@code false} caso contrário
	 */
	boolean existsActiveOwner();

	/**
	 * Verifica se existe outro usuário ativo com o papel OWNER, diferente do
	 * usuário excluído informado. Usado para impedir a desativação/remoção do
	 * papel OWNER do último owner ativo do sistema.
	 *
	 * @param excludedUserId identificador do usuário a ser excluído da verificação
	 * @return {@code true} se existir outro owner ativo além do usuário
	 *         excluído, {@code false} caso contrário
	 */
	boolean existsAnotherActiveOwner(UUID excludedUserId);
}
