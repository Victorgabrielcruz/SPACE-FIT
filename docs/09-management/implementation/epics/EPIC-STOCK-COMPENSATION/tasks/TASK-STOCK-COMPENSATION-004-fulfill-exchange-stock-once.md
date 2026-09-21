# TASK-STOCK-COMPENSATION-004 — Reservar e cumprir estoque de Exchange uma única vez

## Status

BLOCKED

## Priority

HIGH

## Parent Epic

EPIC-STOCK-COMPENSATION

## Objective

Provide reservation/consume/compensate boundary for Exchange with one causal fulfillment movement.

## Why

Exchange requires stock availability and exact-once fulfillment.

## Current State

NOT IMPLEMENTED; generic StockReservation exists without Exchange linkage.

## Target State

Eligible Exchange reserves approved variant and records one EXCHANGE_FULFILLMENT or safe compensation.

## Scope

Reservation cause, expiry/release per approved policy, consume movement, locks and audit.

## Out of Scope

Define Exchange states, choose substitute for customer, or perform logistics.

## Traceability

FR-006; NFR-001/002/004/005/013; BR-020-022; UC-006; ADR-003; PEND-TECH-007/009; CONF-006/007.

## Likely Affected Components

StockReservation/InventoryApplicationService/StockRepository; future Exchange port; catalog migrations.

## Dependencies

HARD: STOCK-COMPENSATION-001 and EXCHANGE-001/002; DECISION: PEND-TECH-007/009.

## Blocking Conditions

Blocked until Exchange eligibility/state and lock order relevant parts defined.

## Implementation Notes

Reuse reservation primitives only if semantics fit; do not force symmetry.

## Security Considerations

Authorized Exchange cause, no variant tampering.

## Concurrency / Idempotency Considerations

exchange×exchange and competing reservation races; exact one movement.

## Data / Migration Impact

POSSIBLE/REQUIRED constraints/reference columns.

## API Impact

NONE public; internal API REQUIRED.

## Observability Impact

Reservation age/failure/fulfillment/compensation metrics.

## Testing Expectations

Concurrency, idempotency, insufficient stock, restart and rollback.

## Acceptance Criteria

- [ ] Only eligible cause reserves
- [ ] Competing reservation safe
- [ ] One fulfillment movement per Exchange
- [ ] Failure releases/compensates per approved semantics.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Reservation/concurrency tests and ledger evidence.

## Handoff Notes

Return/Exchange own eligibility; Catalog owns stock.

