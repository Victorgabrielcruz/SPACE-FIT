package com.spacefit.identity.infrastructure.persistence;

import com.spacefit.identity.application.model.AuditSearchCriteria;
import com.spacefit.identity.application.model.PageRequest;
import com.spacefit.identity.application.model.PageResult;
import com.spacefit.identity.application.port.AuditLogRepository;
import com.spacefit.identity.domain.audit.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Adaptador de infraestrutura que implementa a porta de saída {@link AuditLogRepository} usando
 * Spring Data JPA.
 *
 * <p>Na arquitetura hexagonal deste módulo, esta classe traduz operações de domínio sobre
 * {@link AuditLog} em consultas JPA/Hibernate executadas através de
 * {@link SpringDataAuditLogRepository}, delegando a conversão entre entidade e domínio a
 * {@link IdentityPersistenceMapper}. Reforça a regra de que o log de auditoria é append-only:
 * nenhuma atualização ou remoção é permitida, apenas inserção e consulta.</p>
 */
@Repository
class AuditLogRepositoryAdapter implements AuditLogRepository {

	private final SpringDataAuditLogRepository auditLogs;

	/**
	 * Cria o adaptador de persistência de logs de auditoria.
	 *
	 * @param auditLogs repositório Spring Data usado para acesso à tabela de auditoria
	 */
	AuditLogRepositoryAdapter(SpringDataAuditLogRepository auditLogs) {
		this.auditLogs = auditLogs;
	}

	/**
	 * Persiste um novo registro de auditoria.
	 *
	 * <p>Como o log de auditoria é append-only, a operação falha caso já exista um registro com
	 * o mesmo identificador, prevenindo qualquer tentativa de sobrescrita de um evento já
	 * gravado.</p>
	 *
	 * @param auditLog agregado de domínio a ser persistido
	 * @return o agregado de domínio persistido, reconstruído a partir da entidade salva
	 * @throws IllegalStateException se já existir um registro de auditoria com o mesmo
	 *         identificador
	 */
	@Override
	@Transactional
	public AuditLog save(AuditLog auditLog) {
		if (auditLogs.existsById(auditLog.id())) {
			throw new IllegalStateException("Audit logs are append-only");
		}
		return IdentityPersistenceMapper.toDomain(auditLogs.save(new AuditLogEntity(auditLog)));
	}

	/**
	 * Busca registros de auditoria de forma paginada, aplicando filtros opcionais combinados por
	 * conjunção (AND).
	 *
	 * <p>Os filtros de {@code userId}, {@code action}, {@code resourceType}, {@code resourceId}
	 * e o intervalo de datas ({@code from}/{@code to}) são aplicados somente quando presentes no
	 * critério de busca, construindo dinamicamente uma {@link Specification} JPA. Os resultados
	 * são ordenados pelo timestamp em ordem decrescente (mais recentes primeiro).</p>
	 *
	 * @param criteria critérios de filtro para a busca de registros de auditoria
	 * @param pageRequest parâmetros de paginação (página e tamanho)
	 * @return uma página de resultados contendo os registros de auditoria convertidos para o
	 *         domínio, juntamente com os metadados de paginação
	 */
	@Override
	@Transactional(readOnly = true)
	public PageResult<AuditLog> search(AuditSearchCriteria criteria, PageRequest pageRequest) {
		Specification<AuditLogEntity> specification = (root, query, builder) -> builder.conjunction();
		if (criteria.userId() != null) {
			specification = specification.and((root, query, builder) ->
					builder.equal(root.get("userId"), criteria.userId()));
		}
		if (criteria.action() != null) {
			specification = specification.and((root, query, builder) ->
					builder.equal(root.get("action"), criteria.action()));
		}
		if (criteria.resourceType() != null) {
			specification = specification.and((root, query, builder) ->
					builder.equal(root.get("resourceType"), criteria.resourceType()));
		}
		if (criteria.resourceId() != null) {
			specification = specification.and((root, query, builder) ->
					builder.equal(root.get("resourceId"), criteria.resourceId()));
		}
		if (criteria.from() != null) {
			specification = specification.and((root, query, builder) ->
					builder.greaterThanOrEqualTo(root.get("timestamp"), criteria.from()));
		}
		if (criteria.to() != null) {
			specification = specification.and((root, query, builder) ->
					builder.lessThanOrEqualTo(root.get("timestamp"), criteria.to()));
		}
		org.springframework.data.domain.PageRequest springPage = org.springframework.data.domain.PageRequest.of(
				pageRequest.page(), pageRequest.size(), Sort.by(Sort.Direction.DESC, "timestamp"));
		Page<AuditLogEntity> result = auditLogs.findAll(specification, springPage);
		return new PageResult<>(result.getContent().stream().map(IdentityPersistenceMapper::toDomain).toList(),
				result.getNumber(), result.getSize(), result.getTotalElements());
	}
}
