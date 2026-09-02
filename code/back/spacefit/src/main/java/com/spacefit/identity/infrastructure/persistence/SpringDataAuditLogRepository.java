package com.spacefit.identity.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.UUID;

interface SpringDataAuditLogRepository extends JpaRepository<AuditLogEntity, UUID>,
		JpaSpecificationExecutor<AuditLogEntity> {
}
