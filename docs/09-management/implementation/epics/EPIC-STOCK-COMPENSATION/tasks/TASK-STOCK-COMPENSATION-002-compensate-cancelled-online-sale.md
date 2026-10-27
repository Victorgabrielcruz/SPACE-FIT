# TASK-STOCK-COMPENSATION-002 — Compensar venda online cancelada exatamente uma vez

## Status

BLOCKED

## Priority

CRITICAL

## Parent Epic

EPIC-STOCK-COMPENSATION

## Objective

Expose Catalog boundary that records one ONLINE_SALE_REVERSAL per eligible Cancellation.

## Why

Cancellation must restore stock once without Order owning stock.

## Current State

NOT IMPLEMENTED; reservation/stock locks exist for current flows.

## Target State

Authorized cancellation cause yields exact compensation; retry/replay returns same outcome.

## Scope

Module API/command, cause identity, locks, reservation/sale references, transaction and event/result.

## Out of Scope

Create Cancellation process, execute Refund or use generic RETURN.

## Traceability

FR-002/013; NFR-001/002/004/005/013; BR-005/006/027; UC-003/010; ADR-003/004; SEC-WO-001; CONF-002/006; RISK-FIN-001/004.

## Likely Affected Components

CatalogModuleApi or dedicated port; InventoryApplicationService; StockRepository; movements/reservations.

## Dependencies

HARD: STOCK-COMPENSATION-001, ORDER-ALIGNMENT-001/002, CANCELLATION-002; DECISION: PEND-TECH-009/010.

## Blocking Conditions

PEND-TECH-009/010 DECIDED; permanecem STOCK-COMPENSATION-001 e CANCELLATION-002 (Order001/002 DONE).

## Implementation Notes

Catalog validates cause reference, not client-supplied quantity/value.

## Security Considerations

Only authorized module command; no cross-user/admin forging.

## Concurrency / Idempotency Considerations

cancel×cancel/replay and concurrent stock updates; one movement per cause.

## Data / Migration Impact

POSSIBLE: unique causal constraint from Task 001.

## API Impact

NONE public; internal API REQUIRED.

## Observability Impact

Count/rejected duplicate/reconciliation signal.

## Testing Expectations

Integration, persistence, concurrency, idempotency and rollback.

## Acceptance Criteria

- [ ] One cause creates one reversal
- [ ] Retry returns stable outcome
- [ ] Unauthorized/invalid cause rejected
- [ ] Rollback preserves stock/ledger.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Concurrency tests and ledger evidence.

## Handoff Notes

Order owns cancellation; Catalog owns movement.


## Reconciliação owner — 2026-10-27

PEND-TECH-008/009 DECIDED; formulações anteriores de pendência desses dois IDs são históricas. [Decisão canônica](../../../../decisions/owner-completion-lock-coordination-2026-10-27.md). Permanecem HARDs e demais PENDs/gates da Task, incluindo 004–007 quando aplicáveis; decisão não prova implementação.
