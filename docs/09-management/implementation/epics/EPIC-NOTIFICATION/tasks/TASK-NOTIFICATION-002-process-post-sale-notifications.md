# TASK-NOTIFICATION-002 — Processar notificações pós-venda de forma idempotente

## Status

BLOCKED

## Priority

HIGH

## Parent Epic

EPIC-NOTIFICATION

## Objective

Consume authorized Cancellation/Return/Refund outcomes and persist/recover delivery results.

## Why

FR-009 requires communication, but source processes and module are absent.

## Current State

NOT IMPLEMENTED.

## Target State

Each approved outcome requests at most one logical notification; retries/provider failures remain observable and do not rollback domain state.

## Scope

Handlers, idempotency key, template selection by approved outcome, result persistence and retry integration.

## Out of Scope

Define legal content, execute domain transitions or select provider.

## Traceability

FR-009; NFR-001/003/004/007/008/013; BR-007; UC-008; ADR-004/007; SEC-WO-001; PEND-TECH-010; RISK-OPS-001/RISK-ARCH-001.

## Likely Affected Components

future Notification application/persistence; Messaging handlers; events from Cancellation/Return/Refund.

## Dependencies

HARD: NOTIFICATION-001, MESSAGING-RELIABILITY-001/003 and source capability events.

## Blocking Conditions

Blocked until event contracts/source outcomes exist.

## Implementation Notes

Templates/content must remain approved external artifacts where applicable.

## Security Considerations

PII minimization, safe links/content, provider secrets and authorized contacts.

## Concurrency / Idempotency Considerations

Duplicate/redelivered events map to one logical delivery; retry state durable.

## Data / Migration Impact

REQUIRED/POSSIBLE per boundary; migration only after design.

## API Impact

NONE public unless status/contact projection defined separately.

## Observability Impact

Requested/sent/failed/aged metrics and correlation.

## Testing Expectations

Unit/integration, duplicate, provider failure, late/out-of-order and restart.

## Acceptance Criteria

- [ ] Duplicate event does not duplicate logical communication
- [ ] Provider failure does not revert process
- [ ] Result is recoverable/auditable
- [ ] PII is minimized.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Handler/idempotency tests and sanitized delivery evidence.

## Handoff Notes

Source event authority remains in capability module.

