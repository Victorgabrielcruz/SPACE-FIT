# TASK-RETURN-004 — Processar recebimento, inspeção e resolução autorizados

## Status

BLOCKED

## Priority

CRITICAL

## Parent Epic

EPIC-RETURN

## Objective

Implementar transições administrativas autorizadas de recebimento físico, inspeção e resolução.

## Why

UC-005/BR-017-019 exigem separar request do estado físico; fluxo não existe.

## Current State

NOT IMPLEMENTED.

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

Blocked até PEND-TECH-007 e ator autorizado estarem decididos.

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

- [ ] Cliente não executa transições administrativas.
- [ ] Recebimento e inspeção são fatos separados.
- [ ] Transições inválidas/stale são rejeitadas.
- [ ] Resolução não executa efeitos de outros domínios.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Testes de autorização/state machine e trilha auditável.

## Handoff Notes

Comece pelo Epic pai e pelas fontes em Traceability; confirme o estado atual diretamente no repositório e não resolva PENDs por suposição.

## Legal Gate Reconciliation — 2026-09-30

[Owner decision](../../../../decisions/owner-legal-engineering-decision-2026-09-30.md): PEND-LEGAL-001 remains PENDING / RELEASE GATE, NON-BLOCKING FOR DEVELOPMENT AND CLIENT HOMOLOGATION; PEND-LEGAL-002 business/product DECIDED, contractual validation PENDING / RELEASE GATE. Baseline and versioned provisional content authorize technical AC/DoD. All other HARD/TECH/SEC/INFRA/DATA/OPS blockers remain; this note does not promote this Task/Epic or authorize commercial operation.

## Reconciliação owner — 2026-10-27

PEND-TECH-008/009 DECIDED; formulações anteriores de pendência desses dois IDs são históricas. [Decisão canônica](../../../../decisions/owner-completion-lock-coordination-2026-10-27.md). Permanecem HARDs e demais PENDs/gates da Task, incluindo 004–007 quando aplicáveis; decisão não prova implementação.
