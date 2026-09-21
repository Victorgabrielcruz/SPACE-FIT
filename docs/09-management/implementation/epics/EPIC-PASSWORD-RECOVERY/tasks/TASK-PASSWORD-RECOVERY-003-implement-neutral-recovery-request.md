# TASK-PASSWORD-RECOVERY-003 — Implementar solicitação e reenvio neutros de recovery

## Status

BLOCKED

## Priority

HIGH

## Parent Epic

EPIC-PASSWORD-RECOVERY

## Objective

Expor forgot/request/resend com resposta genérica e criação/substituição segura.

## Why

FR-011 exige início por e-mail sem enumeração; endpoints não existem.

## Current State

NOT IMPLEMENTED.

## Target State

Conta existente/inexistente tem resposta coerente; só elegível gera estado/entrega; reenvio segue policy.

## Scope

API request/resend, normalization, service, limiter hook, audit e event Notification.

## Out of Scope

Validação, reset, provider concreto ou revelar conta.

## Traceability

FR-011; NFR-005/007/012/013; BR-029/030; UC-009; ADR-006; SEC-IDENT-001; PEND-TECH-001/003; CONF-010; RISK-SEC-001/003; TD-002.

## Likely Affected Components

AuthController/boundary auth; Identity application; NormalizedEmail; recovery repository; Notification contract.

## Dependencies

HARD: PASSWORD-RECOVERY-002 e IDENTITY-HARDENING-002; ARCH: MESSAGING-RELIABILITY-001; DELIVERY: NOTIFICATION-003.

## Blocking Conditions

Bloqueada por PEND-TECH-001 e interface de limiter; provider não bloqueia mock.

## Implementation Notes

Resposta genérica não oculta falha operacional interna nos sinais.

## Security Considerations

Enumeração por status/body/timing/efeitos, CSRF e email bombing.

## Concurrency / Idempotency Considerations

Reenvio concorrente e substituição conforme policy.

## Data / Migration Impact

REQUIRED via Task 002.

## API Impact

REQUIRED; path/status/payload documentados quando autorizados.

## Observability Impact

Outcomes agregados e delivery correlation sem PII.

## Testing Expectations

API, enumeration side-effect/timing, resend race e limiter integration.

## Acceptance Criteria

- [ ] Resposta não revela conta
- [ ] Reenvio concorrente segue policy
- [ ] Conta inexistente não gera delivery
- [ ] Limiter usa identidade normalizada.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Contract/API tests e futura evidence adversarial.

## Handoff Notes

Consultar UC-009; não copiar pickup-code legacy.

