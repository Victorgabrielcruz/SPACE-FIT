# TASK-STOCK-COMPENSATION-003 — Reintegrar estoque somente após Return física vendável

## Status

BLOCKED

## Priority

CRITICAL

## Parent Epic

EPIC-STOCK-COMPENSATION

## Objective

Record RETURN movement only for received, inspected and sellable quantity.

## Why

Return request must not imply physical receipt or stock increase.

## Current State

NOT IMPLEMENTED; generic RETURN movement exists/admin can request it.

## Target State

Approved inspection resolution is sole causal source for reintegration.

## Scope

Return cause contract, sellable quantity validation, protected Catalog command, idempotency and audit.

## Out of Scope

Reverse logistics automation, Return state machine or Refund decision.

## Traceability

FR-005/013; NFR-001/002/004/005/013; BR-013/016/017/027; UC-005/010; ADR-003; PEND-TECH-007/009; CONF-006/007; SEC-WO-001.

## Likely Affected Components

Catalog stock domain/application/API; future Return resolution contract; movement ledger.

## Dependencies

HARD: STOCK-COMPENSATION-001 and RETURN-004/005; DECISION: PEND-TECH-007/009.

## Blocking Conditions

Blocked until inspection/resolution and actor semantics approved.

## Implementation Notes

Non-sellable items never increase stock; preserve physical vs financial separation.

## Security Considerations

Authorized inspection only; causal reference prevents mass assignment.

## Concurrency / Idempotency Considerations

Concurrent inspection/replay and stock lock order.

## Data / Migration Impact

POSSIBLE unique causal constraints.

## API Impact

NONE public; internal API REQUIRED.

## Observability Impact

Reintegrated/non-sellable/rejected duplicate metrics.

## Testing Expectations

Domain/integration/concurrency/authorization/rollback.

## Acceptance Criteria

- [ ] Request alone never changes stock
- [ ] Only sellable inspected quantity reintegrates
- [ ] Replay no duplicate
- [ ] Cause audit preserved.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Tests and ledger/query evidence.

## Handoff Notes

Read BR-013-019; do not automate shipping/label/collection.

