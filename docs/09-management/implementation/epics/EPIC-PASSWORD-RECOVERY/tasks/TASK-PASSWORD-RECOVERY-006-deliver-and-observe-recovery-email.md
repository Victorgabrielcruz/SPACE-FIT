# TASK-PASSWORD-RECOVERY-006 — Entregar e observar e-mail de recovery com segurança

## Status

BLOCKED

## Priority

HIGH

## Parent Epic

EPIC-PASSWORD-RECOVERY

## Objective

Integrar recovery ao canal durável aprovado, protegendo conteúdo, retries e neutralidade.

## Why

PEND-TECH-003 mantém provider/canal/política pendentes.

## Current State

NOT IMPLEMENTED.

## Target State

Delivery request mínimo, idempotente e rastreável; atraso/duplicação não reativa código inválido.

## Scope

Contrato Notification, template seguro, correlation, provider config/secrets, delivery result e runbook.

## Out of Scope

Escolher provider, mudar estado por falha ou logar código.

## Traceability

FR-011; NFR-001/003/004/007/008/012/013; BR-029/030; ADR-004/006/007; SEC-IDENT-001; PEND-TECH-003/010; RISK-SEC-001/008; RISK-ARCH-001.

## Likely Affected Components

Recovery event/port; Notification; messaging outbox; provider config.

## Dependencies

HARD: NOTIFICATION-001/003 e MESSAGING-RELIABILITY-001; DECISION: PEND-TECH-003/010; INFRA sandbox.

## Blocking Conditions

Provider real bloqueado por PEND-TECH-003; contract/mock após publication matrix.

## Implementation Notes

Código substituído/expirado permanece inválido após e-mail tardio.

## Security Considerations

Confidentiality, recipient, email bombing, enumeration e secrets.

## Concurrency / Idempotency Considerations

Duplicate delivery não cria novo code.

## Data / Migration Impact

POSSIBLE: delivery results; retention depende PEND-DATA-001.

## API Impact

NONE public; internal contract REQUIRED.

## Observability Impact

Requested/succeeded/failed/aged sem recipient/code.

## Testing Expectations

Contract, duplicate/retry, delayed delivery, provider failure e redaction.

## Acceptance Criteria

- [ ] Duplicate não cria segredo
- [ ] Código inválido continua inválido
- [ ] Falha observável/recuperável
- [ ] Sem segredo na evidência.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Fake/sandbox tests e métricas sanitizadas.

## Handoff Notes

Draft Notification é referência, não decisão.

