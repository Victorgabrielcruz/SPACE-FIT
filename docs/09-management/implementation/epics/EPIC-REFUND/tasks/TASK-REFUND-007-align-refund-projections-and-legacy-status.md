# TASK-REFUND-007 — Alinhar projeções de Refund e PaymentStatus.REFUNDED legado

## Status

BLOCKED

## Priority

HIGH

## Parent Epic

EPIC-REFUND

## Objective

Expose financial summary derived from separate Refund ledger and migrate/deprecate legacy status compatibly.

## Why

CONF-004/TD-001 show PaymentStatus.REFUNDED conflicts with separate ledger.

## Current State

CONFLICTING / NOT IMPLEMENTED.

## Target State

Charge status remains charge truth; customer/admin views derive refund summaries/allocations; legacy data remains interpretable.

## Scope

Data inventory, compatibility strategy, projection/read repository, API/frontend docs and regression.

## Out of Scope

Delete enum/constraint directly, mutate immutable allocations or collapse charge/refund.

## Traceability

FR-012; NFR-004/005/006/008/013; BR-025; UC-007; ADR-002; CONF-004/005; TD-001/002/003.

## Likely Affected Components

PaymentStatus/PaymentEntity; Refund ledger; AdminPaymentController/read repository; customer order projection; migrations.

## Dependencies

HARD: REFUND-003/004; decision/model from REFUND-002.

## Blocking Conditions

Blocked until ledger semantics exist and real legacy data impact analyzed.

## Implementation Notes

Treat REFUNDED as reserved legacy until compatible migration approved.

## Security Considerations

Ownership/minimization; no provider secret/raw metadata in views.

## Concurrency / Idempotency Considerations

Projection updates/retries must be deterministic; source remains ledger.

## Data / Migration Impact

REQUIRED/POSSIBLE compatibility migration based on inventory.

## API Impact

REQUIRED for admin/customer projections; TD-002.

## Observability Impact

Projection lag/divergence signals if asynchronous.

## Testing Expectations

Migration compatibility, API authorization, projection and frontend regression.

## Acceptance Criteria

- [ ] Views derive refund from ledger
- [ ] Legacy rows readable
- [ ] Charge status not used as new refund authority
- [ ] Cross-user data denied.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Data inventory, migration/API tests and docs.

## Handoff Notes

TD-001 is resolved only after data compatibility evidence.

