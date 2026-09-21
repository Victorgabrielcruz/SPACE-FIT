# TASK-REFUND-006 — Reconciliar webhooks, resultados ambíguos e recovery de Refund

## Status

BLOCKED

## Priority

CRITICAL

## Parent Epic

EPIC-REFUND

## Objective

Converge local obligation/attempt state with provider truth without false negative or duplicate effect.

## Why

RISK-FIN-005/006 and SEC-WO-001 require authenticity, replay handling and reconciliation.

## Current State

NOT IMPLEMENTED for Refund; charge webhook/inbox exists partially.

## Target State

Valid webhooks/query/recovery converge monotonically; invalid/replayed/out-of-order input cannot alter state incorrectly.

## Scope

Signature/freshness, inbox/dedupe, status query, reconciliation worker, crash recovery and runbook hooks.

## Out of Scope

Assume charge webhook contract applies, trust client data or auto-resolve unknown without policy.

## Traceability

FR-007/012; NFR-001-007/013; BR-011/012/025/028; ADR-002/004/007; PEND-TECH-005/006/010; SEC-WO-001; RISK-FIN-003/005/006.

## Likely Affected Components

Refund worker/ledger; MercadoPago webhook controller/verifier patterns; JdbcOrderWebhookInbox; reconciliation service.

## Dependencies

HARD: REFUND-005; MESSAGING-RELIABILITY-003/004; OPERATIONS-READINESS-002; provider contract.

## Blocking Conditions

Blocked until provider webhook/query behavior and recovery decisions approved.

## Implementation Notes

Do not copy current order webhook blindly; confirm official Refund semantics/freshness.

## Security Considerations

Forgery, replay, duplicate/out-of-order, secret rotation and least privilege.

## Concurrency / Idempotency Considerations

refund×webhook, webhook×webhook, out-of-order and restart.

## Data / Migration Impact

POSSIBLE/REQUIRED inbox/reconciliation tables/constraints.

## API Impact

REQUIRED external webhook and admin/internal reconciliation contracts.

## Observability Impact

Lag/unknown/invalid signature/replay/reconciliation outcomes.

## Testing Expectations

Security, integration, idempotency, concurrency, fault injection and sandbox.

## Acceptance Criteria

- [ ] Invalid webhook changes no finance state
- [ ] Duplicate/out-of-order converge safely
- [ ] Unknown result blocks unsafe retry
- [ ] Reconciliation detects divergence.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Adversarial/integration tests and reconciliation reports.

## Handoff Notes

Current charge controls are evidence patterns, not proof for Refund.

