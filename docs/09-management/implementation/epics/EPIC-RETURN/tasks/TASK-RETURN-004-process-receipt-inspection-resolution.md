# TASK-RETURN-004 — Processar recebimento, inspeção e resolução autorizados

## Status

DONE

## Priority

CRITICAL

## Parent Epic

EPIC-RETURN

## Objective

Implementar transições administrativas autorizadas de recebimento físico, inspeção e resolução.

## Why

UC-005/BR-017-019 exigem separar request do estado físico; fluxo não existe.

## Current State

Operação administrativa local implementada e validada em PostgreSQL real na Sprint 17, com fatos distintos, motivo persistido, autoridade por ação, replay, stale e auditoria transacional. [Contrato](../../../../../03-architecture/return-administration-contract.md).

## Target State

Somente ator autorizado registra fatos físicos e resolução estruturada, com trilha auditável.

## Scope

Commands/APIs internas, guards de estado/role, condição física, resolução aprovada e audit trail.

## Out of Scope

Automação logística, execução de Refund/Stock/Exchange ou política jurídica.

## Traceability

FR-005/008/010; NFR-001-007/013; BR-017-019/023/026; UC-005/008/010; ADR-003; PEND-TECH-007; PEND-LEGAL-001/002; CONF-007; SEC-WO-001.

## Likely Affected Components

Return application/admin controller/domain/repository; security configuration; audit.

## Dependencies

HARD: RETURN-002; DECISION: RETURN-001; SECURITY: roles/authorities canônicos.

## Blocking Conditions

Entrada verificada em 2026-11-09. Return001 e Return002 DONE localmente e PEND-TECH-007 DECIDED no recorte MVP. O perfil OWNER pode operar com guarda por permissão específica de cada ação e revalidação conforme o contrato. EMPLOYEE e MANAGER seguem reservados. A entrada autoriza planejamento dos critérios próprios de recebimento, inspeção e resolução. [Arquitetura de segurança](../../../../../05-security/security-architecture.md) · [Review da Sprint 16](../../../../../../support/evidence/testing/phase-17-sprint-16-2026-11-09.md).

Compromisso único da [Sprint 17](../../../../sprints/sprint-17.md). A evidência operacional local cobre OWNER e as guardas de autoridade por ação. Delegação operacional a perfis reservados aguarda decisão própria. Execução concluída e revisão independente pendente.

## Implementation Notes

Registrar resultado estruturado; não derivar automaticamente resultado financeiro ou vendabilidade.

## Security Considerations

Privilege boundary, least privilege, mass-assignment protection e audit attribution.

## Concurrency / Idempotency Considerations

Optimistic/pessimistic mechanism conforme PEND-TECH-009; stale transitions rejected.

## Data / Migration Impact

POSSIBLE/REQUIRED conforme modelo aprovado.

## API Impact

REQUIRED para operação administrativa aprovada.

## Observability Impact

Audit de ator, estado anterior/novo e correlação, sem PII excessiva.

## Testing Expectations

Authorization/privilege, API, state machine, stale update e audit.

## Acceptance Criteria

- [x] Cliente não executa transições administrativas.
- [x] Recebimento e inspeção são fatos separados.
- [x] Transições inválidas/stale são rejeitadas.
- [x] Resolução não executa efeitos de outros domínios.

## Definition of Done

- [x] Escopo aprovado implementado sem ampliar decisões pendentes.
- [x] Critérios de aceite e testes aplicáveis aprovados.
- [x] Migrations, contratos e segurança validados quando aplicável.
- [x] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [x] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Testes de autorização/state machine e trilha auditável.

[Evidência da Phase 16](../../../../../../support/evidence/testing/sprint-17-return-administration.md) mapeia os quatro critérios e o DoD aos testes, migrations, contrato, resultados e manifesto. Pós-correção do motivo, 43 focais e 717 testes integrais passaram com exit 0. A integral usou timeout Hikari efêmero de 1000 ms e BUG-TEST-001 permanece OPEN. Phase 17 concluída tecnicamente em 2026-11-11. [Review independente](../../../../../../support/evidence/testing/phase-17-sprint-17-2026-11-11.md). GitHub PENDING / NOT VERIFIED.

## Handoff Notes

Comece pelo Epic pai e pelas fontes em Traceability; confirme o estado atual diretamente no repositório e não resolva PENDs por suposição.

## Legal Gate Reconciliation — 2026-09-30

[Owner decision](../../../../decisions/owner-legal-engineering-decision-2026-09-30.md): PEND-LEGAL-001 remains PENDING / RELEASE GATE, NON-BLOCKING FOR DEVELOPMENT AND CLIENT HOMOLOGATION; PEND-LEGAL-002 business/product DECIDED, contractual validation PENDING / RELEASE GATE. Baseline and versioned provisional content authorize technical AC/DoD. All other HARD/TECH/SEC/INFRA/DATA/OPS blockers remain; this note does not promote this Task/Epic or authorize commercial operation.

## Reconciliação owner — 2026-10-27

PEND-TECH-008/009 DECIDED; formulações anteriores de pendência desses dois IDs são históricas. [Decisão canônica](../../../../decisions/owner-completion-lock-coordination-2026-10-27.md). Permanecem HARDs e demais PENDs/gates da Task, incluindo 004–007 quando aplicáveis; decisão não prova implementação.
