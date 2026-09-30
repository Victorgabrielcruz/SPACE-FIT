# TASK-NOTIFICATION-004 — Expor contato operacional autorizado

## Status

BLOCKED

## Priority

HIGH

## Parent Epic

EPIC-NOTIFICATION

## Objective

Provide minimal operational contact to eligible actors for Return/post-sale follow-up.

## Why

FR-010 requires authorized visibility; exact Return context is absent.

## Current State

NOT IMPLEMENTED.

## Target State

Only authenticated/authorized owner/customer context receives minimal approved contact information.

## Scope

Projection/query/API, ownership check, data minimization, audit and documentation.

## Out of Scope

Automate reverse logistics, make contact authority, expose unrestricted PII or choose legal policy.

## Traceability

FR-010; NFR-004/005/007/008/011/013; UC-008; PEND-TECH-007; PEND-DATA-001; PEND-LEGAL-001; RISK-LEGAL-001.

## Likely Affected Components

Customer/Identity authorization; future Return projection; Notification API/docs.

## Dependencies

HARD: RETURN-002/003 and NOTIFICATION-001; DECISION/RELEASE: PEND-TECH-007, DATA, LEGAL.

## Blocking Conditions

Blocked until Return actor/context fields defined; privacy/legal blocks release.

## Implementation Notes

Return truth remains in Return; contact is a projection.

## Security Considerations

IDOR/BOLA, least data, audit and abuse prevention.

## Concurrency / Idempotency Considerations

Cache/retry cannot cross users or expose stale unauthorized data.

## Data / Migration Impact

POSSIBLE: contact source/projection; retention external.

## API Impact

REQUIRED.

## Observability Impact

Access granted/denied audit without logging contact unnecessarily.

## Testing Expectations

API authorization, cross-user, minimization and regression.

## Acceptance Criteria

- [ ] Unauthorized/cross-user access denied
- [ ] Only approved fields exposed
- [ ] Access audited safely
- [ ] No logistics automation introduced.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Security/API tests and approved data classification.

## Handoff Notes

Read FR-010 and Return actor decision before defining DTO.

## Legal Gate Reconciliation — 2026-09-30

[Owner decision](../../../../decisions/owner-legal-engineering-decision-2026-09-30.md): PEND-LEGAL-001 remains PENDING / RELEASE GATE, NON-BLOCKING FOR DEVELOPMENT AND CLIENT HOMOLOGATION; PEND-LEGAL-002 business/product DECIDED, contractual validation PENDING / RELEASE GATE. Baseline and versioned provisional content authorize technical AC/DoD. All other HARD/TECH/SEC/INFRA/DATA/OPS blockers remain; this note does not promote this Task/Epic or authorize commercial operation.
