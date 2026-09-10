package com.spacefit.identity.application.port;

import com.spacefit.identity.domain.authorization.Role;
import com.spacefit.identity.domain.authorization.RoleCode;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Porta (arquitetura hexagonal) que define o contrato de persistência para
 * papéis (roles) do sistema. A implementação de infraestrutura deve fornecer
 * consultas por código e listagens dos papéis cadastrados, tipicamente
 * apoiada em dados de referência (seed) pré-carregados.
 */
public interface RoleRepository {

	/**
	 * Busca um papel pelo seu código único.
	 *
	 * @param code código do papel a ser localizado
	 * @return um {@link Optional} contendo o papel encontrado, ou vazio caso não exista
	 */
	Optional<Role> findByCode(RoleCode code);

	/**
	 * Lista todos os papéis cadastrados no sistema.
	 *
	 * @return lista com todos os papéis cadastrados
	 */
	List<Role> findAll();

	/**
	 * Busca todos os papéis cujos códigos estejam contidos no conjunto informado.
	 *
	 * @param codes conjunto de códigos de papéis a serem buscados
	 * @return conjunto de papéis encontrados correspondentes aos códigos
	 *         informados (pode conter menos elementos que {@code codes} caso
	 *         algum código não exista)
	 */
	Set<Role> findAllByCode(Set<RoleCode> codes);
}
