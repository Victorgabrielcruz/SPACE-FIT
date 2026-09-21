# TASK-REFUND-005 — Executar Refund attempts idempotentes no provider

## Status

BLOCKED

## Priority

CRITICAL

## Parent Epic

EPIC-REFUND

## Objective

Process persisted obligations through validated provider with explicit attempt and ambiguous-result handling.

## Why

No Refund adapter/worker exists; blind retry can duplicate external movement.

## Current State

NOT IMPLEMENTED.

## Target State

Worker claims obligation, persists attempt/idempotency, calls approved API and records known/ambiguous result conservatively.

## Scope

Provider port/adapter, claim/lease, attempt instruction protection, worker, retry classification and fake/sandbox.

## Out of Scope

Guess Mercado Pago API, create obligation or reconcile ambiguity as success/failure without evidence.

## Traceability

FR-007; NFR-001/002/003/006/007/013; BR-010-012/028; ADR-002/004/007; PEND-TECH-005/006; SEC-WO-001; RISK-FIN-002/003/006.

## Likely Affected Components

Refund ledger/worker; PaymentProvider patterns; MercadoPago config/client; messaging/recovery primitives.

## Dependencies

HARD: REFUND-001/002/003; MESSAGING-RELIABILITY-003; INFRA provider config.

## Blocking Conditions

Blocked until official contract and claim/retry decisions approved.

## Implementation Notes

Persist first; never blind retry after timeout/unknown.

## Security Considerations

Protect idempotency keys, credentials, provider ids and financial authority.

## Concurrency / Idempotency Considerations

refund×refund, worker×worker, timeout, crash before/after response, lease expiry.

## Data / Migration Impact

REQUIRED attempt/claim state from Task 003; possible additional migration by decision.

## API Impact

NONE public; provider API external REQUIRED.

## Observability Impact

Attempt age/status/ambiguity/retry metrics and sanitized logs.

## Testing Expectations

Unit/provider fake, integration, concurrency, fault injection and sandbox authorized.

## Acceptance Criteria

- [ ] External call only after durable obligation/attempt
- [ ] No blind retry on ambiguity
- [ ] One active claim
- [ ] Secrets absent from evidence.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Fake/sandbox tests, fault logs and provider request correlation.

## Handoff Notes

Use REFUND-001 facts only; current charge clients are patterns, not contract.

