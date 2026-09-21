# TASK-REFUND-003 — Persistir Refund, attempts e allocations imutáveis

## Status

BLOCKED

## Priority

CRITICAL

## Parent Epic

EPIC-REFUND

## Objective

Implement durable Refund obligation ledger and immutable allocations/attempt history.

## Why

FR-007/008 require persist-first obligation; entities/tables absent.

## Current State

NOT IMPLEMENTED.

## Target State

Refund/Attempt/Allocation schemas enforce approved states, references, amounts, uniqueness and history.

## Scope

Domain model, repositories, mappings, additive Flyway migrations, constraints/indexes and migration tests.

## Out of Scope

Provider calls, worker, source process implementation or edit existing migration.

## Traceability

FR-007/008/012; NFR-001/002/004/006/008/013; BR-008-012/023/025/026; UC-007; ADR-002; CONF-004/005; TD-001/003; SEC-WO-001; RISK-FIN-001/002.

## Likely Affected Components

new payment refund domain/persistence; Payment entities; migrations payment; PostgreSQL tests.

## Dependencies

HARD/DECISION: REFUND-002; provider-independent portions do not require REFUND-001.

## Blocking Conditions

Blocked until enum/constraint/idempotency decisions approved.

## Implementation Notes

PaymentStatus.REFUNDED remains legacy until Task 007 compatibility; never edit old constraint migration.

## Security Considerations

Amounts server-derived, immutable history, ownership references and least data.

## Concurrency / Idempotency Considerations

Constraints/locking prevent duplicate obligation/allocation and over-commit.

## Data / Migration Impact

REQUIRED: additive tables, constraints, indexes, compatibility plan.

## API Impact

NONE initially.

## Observability Impact

Audit state transitions without provider secrets/PII.

## Testing Expectations

Domain, persistence, migration, constraint and concurrent insert tests.

## Acceptance Criteria

- [ ] Obligation persists before side effect
- [ ] Allocations immutable
- [ ] Constraints reject duplicate/invalid totals
- [ ] 41 migration baseline remains valid.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Migration/persistence/concurrency tests and schema docs.

## Handoff Notes

Inspect SQL directly because TD-003.

