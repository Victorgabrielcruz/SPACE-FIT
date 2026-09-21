# TASK-REFUND-001 — Validar contrato oficial Mercado Pago para Refund

## Status

READY WITH OPEN DEPENDENCIES

## Priority

CRITICAL

## Parent Epic

EPIC-REFUND

## Objective

Document current official product/API behavior needed by Refund without implementing it.

## Why

PEND-TECH-005 blocks adapter, idempotency, partial refund, webhook and reconciliation details.

## Current State

EXTERNAL VALIDATION REQUIRED / NOT VALIDATED.

## Target State

Canonical evidence records endpoint/product, auth, idempotency, status/query, webhooks, errors, insufficient balance and sandbox limits.

## Scope

Official docs review, authorized sandbox questions, evidence date/version and PEND update.

## Out of Scope

Call real production, invent provider behavior or implement adapter.

## Traceability

FR-007/008; NFR-006/013; ADR-002/007; PEND-TECH-005; SEC-WO-001; RISK-FIN-003/005/006; EPIC-REFUND.

## Likely Affected Components

docs integration; provider official docs/evidence; existing MercadoPago order clients for comparison.

## Dependencies

EXTERNAL: access to official current docs/sandbox; owner authorization for any sandbox action.

## Blocking Conditions

Research can start; completion blocked if official product/account context unavailable.

## Implementation Notes

Separate facts, inference and unanswered provider questions.

## Security Considerations

Do not expose credentials; validate webhook authenticity material.

## Concurrency / Idempotency Considerations

Confirm provider idempotency/replay/status ordering, not assume.

## Data / Migration Impact

NONE.

## API Impact

NONE implementation; provider contract documentation only.

## Observability Impact

Record source/date/product/version.

## Testing Expectations

Document review and optional non-destructive authorized sandbox plan.

## Acceptance Criteria

- [ ] All listed provider questions have cited answer or explicit unknown
- [ ] PEND-TECH-005 updated
- [ ] No production action/secrets
- [ ] Implementation Tasks know blockers.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Official links/snapshots and reviewed contract note.

## Handoff Notes

This Task plans/records external validation; Phase 13 itself does not browse provider.

