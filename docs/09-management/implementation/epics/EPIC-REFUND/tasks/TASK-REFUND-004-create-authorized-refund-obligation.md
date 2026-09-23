# TASK-REFUND-004 — Criar obrigação de Refund com valor autoritativo

## Status

BLOCKED

## Priority

CRITICAL

## Parent Epic

EPIC-REFUND

## Objective

Create idempotent Refund obligation from authorized Cancellation/Return cause with eligible server-derived amount.

## Why

Frontend/client must never choose Payment/provider/amount and over-refund must be impossible.

## Current State

NOT IMPLEMENTED.

## Target State

Authorized cause commits eligible amount once; ownership/allocations enforce refund <= eligible.

## Scope

Application service/port, source cause validation, Payment/order lookup, committed amount transaction and audit.

## Out of Scope

Execute provider, implement source process or accept arbitrary amount/id.

## Traceability

FR-007/008/012; NFR-001/002/005/006/013; BR-008/009/016/023/025/026; UC-007; ADR-002; SEC-WO-001; RISK-FIN-001/004.

## Likely Affected Components

Refund ledger/repository; PaymentRepository; source process ports; current actor/authorization.

## Dependencies

HARD: REFUND-003; source Cancellation/Return contracts; DECISION: PEND-TECH-006/009.

## Blocking Conditions

Blocked until ledger and source cause contracts exist.

## Implementation Notes

Derive amount from persisted order/payment/return allocations.

## Security Considerations

IDOR/BOLA, tampering, mass assignment, over-refund and audit.

## Concurrency / Idempotency Considerations

refund×refund and concurrent source requests; serializable invariant via locks/constraints.

## Data / Migration Impact

REQUIRED on ledger; no extra migration presumed.

## API Impact

POSSIBLE/REQUIRED for internal/public command, with DTO not accepting authority fields.

## Observability Impact

Committed/rejected/duplicate outcomes and eligible balance.

## Testing Expectations

Unit/integration/API security, parameter tampering, concurrency/idempotency.

## Acceptance Criteria

- [ ] Client cannot choose amount/payment/provider
- [ ] Sum committed <= eligible under race
- [ ] Same cause returns same obligation
- [ ] Cross-user rejected.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Concurrency/security tests and ledger queries.

## Handoff Notes

SEC-WO-001 stays open after functional pass.

