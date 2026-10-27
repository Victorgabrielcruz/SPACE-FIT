# TASK-NOTIFICATION-003 — Integrar entrega de e-mail de recovery

## Status

BLOCKED

## Priority

CRITICAL

## Parent Epic

EPIC-NOTIFICATION

## Objective

Deliver temporary recovery code through provider/channel approved by PEND-TECH-003.

## Why

Password recovery cannot complete without protected delivery; provider remains undecided.

## Current State

NOT IMPLEMENTED.

## Target State

Provider adapter/templates/secrets deliver minimal content through durable path with observable result.

## Scope

Provider validation, adapter, template, secret config, fake/sandbox, failure mapping and runbook.

## Out of Scope

Choose provider without decision, log code, expose account existence or mint code on retry.

## Traceability

FR-011; NFR-003/004/007/008/012/013; BR-029/030; UC-009; ADR-006/007; SEC-IDENT-001; PEND-TECH-003; RISK-SEC-001/008.

## Likely Affected Components

future Notification provider port/adapter; infra secrets; Password Recovery event; email template.

## Dependencies

HARD: NOTIFICATION-001 e INFRASTRUCTURE-READINESS-004; DECISION: PEND-TECH-003. INPUT de contrato: PASSWORD-RECOVERY-006, sem exigir seu DONE integral; adapter precede integração do producer, conforme mapeamento acíclico da Phase 14.

## Blocking Conditions

INPUT contrato producer PASSWORD-RECOVERY-006, não seu DONE integral, conforme Phase 14. HARD NOTIFICATION-001 e INFRASTRUCTURE-READINESS-004; PEND-TECH-003 e provider validation permanecem. Fake não dispensa provider do escopo inteiro.

## Implementation Notes

Provider-specific behavior must be verified against official docs/sandbox.

## Security Considerations

Code/recipient confidentiality, anti-enumeration, quotas and secret handling.

## Concurrency / Idempotency Considerations

Provider retry must not mint/reuse invalid secret; duplicate send policy approved.

## Data / Migration Impact

POSSIBLE result persistence; retention PEND-DATA-001.

## API Impact

NONE public.

## Observability Impact

Delivery latency/failure/quota signals without recipient/code.

## Testing Expectations

Adapter contract, fake, sandbox authorized, duplicate/delay/failure/redaction.

## Acceptance Criteria

- [ ] Only approved provider/channel used
- [ ] Secret never logged
- [ ] Failure/delay observable
- [ ] Late message cannot reactivate code.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Official provider validation, fake/sandbox tests and config evidence.

## Handoff Notes

No real third-party traffic without authorization.


## Reavaliação do backlog — 2026-10-27

Classificação C/D/E/G. INPUT contrato producer PASSWORD-RECOVERY-006, não seu DONE integral, conforme Phase 14. HARD NOTIFICATION-001 e INFRASTRUCTURE-READINESS-004; PEND-TECH-003 e provider validation permanecem. Fake não dispensa provider do escopo inteiro. [Checkpoint e evidência](../../../../../../support/assessments/audit/pending-backlog-checkpoint-2026-10-27.md). Escopo, AC e DoD preservados; nenhuma Sprint atribuída e nenhuma implementação realizada.
