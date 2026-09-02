package com.spacefit.identity.application.port;

import com.spacefit.identity.application.model.AuditSearchCriteria;
import com.spacefit.identity.application.model.PageRequest;
import com.spacefit.identity.application.model.PageResult;
import com.spacefit.identity.domain.audit.AuditLog;

public interface AuditLogRepository {

	AuditLog save(AuditLog auditLog);

	PageResult<AuditLog> search(AuditSearchCriteria criteria, PageRequest pageRequest);
}
