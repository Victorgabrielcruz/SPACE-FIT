package com.spacefit.identity.application.port;

import com.spacefit.identity.application.model.AuditSearchCriteria;
import com.spacefit.identity.application.model.PageRequest;
import com.spacefit.identity.application.model.PageResult;
import com.spacefit.identity.domain.audit.AuditLog;

/**
 * Porta (arquitetura hexagonal) que define o contrato de persistência para
 * registros de auditoria. A implementação de infraestrutura (adaptador
 * "driven") deve fornecer a gravação e a busca paginada dos registros,
 * tipicamente através de um banco de dados relacional.
 */
public interface AuditLogRepository {

	/**
	 * Persiste um novo registro de auditoria.
	 *
	 * @param auditLog entidade de domínio representando o evento de auditoria a ser salvo
	 * @return a entidade persistida (pode incluir campos gerados pela infraestrutura)
	 */
	AuditLog save(AuditLog auditLog);

	/**
	 * Busca registros de auditoria de forma paginada, aplicando os critérios de
	 * filtro informados.
	 *
	 * @param criteria    critérios de filtragem dos registros de auditoria
	 * @param pageRequest parâmetros de paginação (página e tamanho)
	 * @return página de resultados contendo os registros de auditoria que
	 *         atendem aos critérios informados
	 */
	PageResult<AuditLog> search(AuditSearchCriteria criteria, PageRequest pageRequest);
}
