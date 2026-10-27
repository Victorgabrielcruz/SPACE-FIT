# TASK-COMPLETION-003 — Aplicar conclusão idempotente e reconciliável

## Status

BLOCKED

## Priority

CRITICAL

## Parent Epic

EPIC-COMPLETION

## Objective

Permitir transição final apenas quando checklist aprovado estiver integralmente satisfeito.

## Why

BR-027 e SEC-WO-001 exigem impedir conclusão prematura/duplicada e suportar recovery.

## Current State

NOT IMPLEMENTED.

## Target State

Transição protegida e auditável é idempotente sob concorrência/retry e reconciliável após falha.

## Scope

Completion evaluator, transactional guard/lock aprovado, transition, reconciliation e fault/concurrency tests.

## Out of Scope

Executar efeitos ou escolher lock ordering PEND-TECH-009.

## Traceability

FR-013; NFR-002/004/006/007/009/013; BR-027; UC-003/010; ADR-001/003/007; PEND-TECH-009/010; CONF-005-007; SEC-WO-001; RISK-FIN-002/003/006; RISK-OPS-001.

## Likely Affected Components

Completion service/repository; source process transitions; operations reconciliation.

## Dependencies

HARD: COMPLETION-002 e todos os checklist effects; DECISION: PEND-TECH-009; RELEASE: OPERATIONS-READINESS.

## Blocking Conditions

PEND-TECH-009 DECIDED; permanecem HARD COMPLETION-002 e efeitos obrigatórios implementados, além dos gates próprios de operação.

## Implementation Notes

Falha de efeito mantém incomplete/recoverable; não marcar concluído por timeout.

## Security Considerations

Somente server-side; immutable audit and authorization of operational repair.

## Concurrency / Idempotency Considerations

completion×completion, late/out-of-order evidence, retry e reconciliation.

## Data / Migration Impact

POSSIBLE version/constraint conforme decisão.

## API Impact

POSSIBLE status/internal repair contract.

## Observability Impact

Premature attempts, aging, reconciliation success/failure.

## Testing Expectations

Concurrency, idempotency, fault injection, restart, reconciliation e regression.

## Acceptance Criteria

- [ ] Checklist incompleto nunca conclui.
- [ ] Concorrência gera uma conclusão.
- [ ] Falha/restart não perde nem duplica selos.
- [ ] Reconciliation corrige projeção sem forjar efeito.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Testes concorrentes/falha e trilha de conclusão.

## Handoff Notes

Comece pelo Epic pai e pelas fontes em Traceability; confirme o estado atual diretamente no repositório e não resolva PENDs por suposição.


## Reconciliação owner — 2026-10-27

PEND-TECH-008/009 DECIDED; formulações anteriores de pendência desses dois IDs são históricas. [Decisão canônica](../../../../decisions/owner-completion-lock-coordination-2026-10-27.md). Permanecem HARDs e demais PENDs/gates da Task, incluindo 004–007 quando aplicáveis; decisão não prova implementação.

## Dependência satisfeita — Sprint 10

COMPLETION-001 DONE e [checklist definido](../../../../../03-architecture/completion-checklists.md). Permanecem os outros HARDs e contratos/outcomes de runtime da Task. Nenhuma promoção automática para Ready.
