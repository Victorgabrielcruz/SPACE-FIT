# TASK-NOTIFICATION-005 — Validar idempotência, falhas e observabilidade de Notification

## Status

BLOCKED

## Priority

HIGH

## Parent Epic

EPIC-NOTIFICATION

## Objective

Prove target notifications recover without duplicating domain effects or leaking data.

## Why

Implementation evidence is absent for all target flows.

## Current State

NOT TESTED / NOT VALIDATED.

## Target State

Automated tests cover duplicate, retry, provider failure, delay, redaction and authorized contact.

## Scope

Notification integration suite, provider fake/sandbox, evidence and operations hooks.

## Out of Scope

Close SEC work orders alone or run destructive tests outside authorized environment.

## Traceability

NFR-001/003/004/005/007/008/013; SEC-WO-001/SEC-IDENT-001; RISK-OPS-001/RISK-SEC-008.

## Likely Affected Components

Notification tests; messaging test harness; provider fake; security evidence matrix.

## Dependencies

HARD: NOTIFICATION-002/003/004; MESSAGING-RELIABILITY-005; QUALITY-GATE-004.

## Blocking Conditions

Blocked until implementations exist and authorized target available.

## Implementation Notes

Record environment/version and residual untested paths.

## Security Considerations

Test PII/log redaction, enumeration side effects and authorization.

## Concurrency / Idempotency Considerations

Duplicate and out-of-order events; crash before/after send result.

## Data / Migration Impact

NONE beyond test fixtures.

## API Impact

REQUIRED for contact tests.

## Observability Impact

Verify metrics/logs are useful and sanitized.

## Testing Expectations

Integration, security, fault injection, idempotency and sandbox.

## Acceptance Criteria

- [ ] All target flows have deterministic tests
- [ ] Duplicates do not duplicate logical effect
- [ ] Failures observable/recoverable
- [ ] Evidence states limitations.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Automated reports and sanitized evidence package.

## Handoff Notes

Validation complements capability controls; never changes domain truth.

