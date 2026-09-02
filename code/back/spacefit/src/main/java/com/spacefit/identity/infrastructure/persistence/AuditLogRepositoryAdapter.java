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

@Repository
final class AuditLogRepositoryAdapter implements AuditLogRepository {

	private final SpringDataAuditLogRepository auditLogs;

	AuditLogRepositoryAdapter(SpringDataAuditLogRepository auditLogs) {
		this.auditLogs = auditLogs;
	}

	@Override
	@Transactional
	public AuditLog save(AuditLog auditLog) {
		if (auditLogs.existsById(auditLog.id())) {
			throw new IllegalStateException("Audit logs are append-only");
		}
		return IdentityPersistenceMapper.toDomain(auditLogs.save(new AuditLogEntity(auditLog)));
	}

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
