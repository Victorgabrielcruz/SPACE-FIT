# TASK-REFUND-002 — Fechar decisões do modelo, transições e recovery de Refund

## Status

READY WITH OPEN DEPENDENCIES

## Priority

CRITICAL

## Parent Epic

EPIC-REFUND

## Objective

Prepare and obtain authorized decisions for Refund/Attempt states, constraints, idempotency, claim/lease and reconciliation.

## Why

PEND-TECH-004/006 block concrete persistence/workers.

## Current State

PENDING; conceptual ledger is decided, details are not.

## Target State

Approved decision extends ADR-002 without changing its invariants.

## Scope

Alternatives, state diagrams, constraint/lock/recovery analysis, provider evidence incorporation and owner decision.

## Out of Scope

Implement model, invent enums/lease/retention or weaken persist-first/over-refund invariants.

## Traceability

FR-007/008/012; NFR-001/002/006/013; BR-008-012/023/025/026/028; ADR-002/007; PEND-TECH-004/006/009; SEC-WO-001; RISK-FIN-001-006.

## Likely Affected Components

pending decisions; ADR-002; Payment attempt/recovery/inbox primitives; direct payment migrations.

## Dependencies

HARD input: REFUND-001 for provider-specific choices; DECISION: owner/security review.

## Blocking Conditions

Can prepare now; completion waits official provider evidence and decision.

## Implementation Notes

Keep Payment charge and Refund ledgers separate; committed amount semantics immutable.

## Security Considerations

Cover over-refund, ambiguous result, IDOR/BOLA, replay and residual risk.

## Concurrency / Idempotency Considerations

Map global lock order dependency PEND-TECH-009 and claims.

## Data / Migration Impact

NONE in decision Task.

## API Impact

NONE.

## Observability Impact

Define required signals without thresholds.

## Testing Expectations

Model checking/review and planned concurrency cases.

## Acceptance Criteria

- [ ] All PEND-TECH-004/006 questions have decisions or explicit blockers
- [ ] Invariants preserved
- [ ] Lock/transaction boundaries documented
- [ ] ADR/PEND updated after approval.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Approved state/constraint/recovery decision record.

## Handoff Notes

Do not treat current PaymentAttempt as RefundAttempt.


## Reconciliação owner — 2026-10-27

PEND-TECH-008/009 DECIDED; formulações anteriores de pendência desses dois IDs são históricas. [Decisão canônica](../../../../decisions/owner-completion-lock-coordination-2026-10-27.md). Permanecem HARDs e demais PENDs/gates da Task, incluindo 004–007 quando aplicáveis; decisão não prova implementação.
