package com.spacefit.identity.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.UUID;

/**
 * Repositório técnico Spring Data JPA para a entidade {@link AuditLogEntity}.
 *
 * <p>Combina {@link JpaRepository}, que fornece as operações CRUD básicas, com
 * {@link JpaSpecificationExecutor}, que permite a construção de consultas dinâmicas via
 * {@link org.springframework.data.jpa.domain.Specification}, usadas por
 * {@link AuditLogRepositoryAdapter#search} para filtrar registros de auditoria por múltiplos
 * critérios opcionais. É um detalhe de implementação interno ao pacote {@code persistence}, não
 * exposto diretamente à camada de aplicação.</p>
 */
interface SpringDataAuditLogRepository extends JpaRepository<AuditLogEntity, UUID>,
		JpaSpecificationExecutor<AuditLogEntity> {
}
