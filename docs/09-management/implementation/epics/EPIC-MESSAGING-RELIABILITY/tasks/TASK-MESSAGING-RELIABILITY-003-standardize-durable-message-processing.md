# TASK-MESSAGING-RELIABILITY-003 — Padronizar claim, lease, inbox e recovery duráveis

## Status

BLOCKED

## Priority

CRITICAL

## Parent Epic

EPIC-MESSAGING-RELIABILITY

## Objective

Aplicar semantics aprovadas de claim/lease/deduplication/recovery aos transportes externos críticos.

## Why

Implementações atuais variam por fluxo e novos efeitos financeiros dependem de recovery conservador.

## Current State

PARTIALLY IMPLEMENTED; OutboxStateService, OutboxDispatcher e processed messages existem.

## Target State

Mensagens externas têm claim exclusivo, lease/retry/recovery e inbox quando necessário, sem perda/duplicação.

## Scope

Primitives comuns, persistence/config, handler invocation, failure classification e compatibility.

## Out of Scope

Definir cada publicação futura antes da matriz ou alterar regras de domínio.

## Traceability

NFR-001/002/003/007/013; ADR-002/004/007; PEND-TECH-006/010; RISK-OPS-001/RISK-ARCH-001/RISK-FIN-002.

## Likely Affected Components

messaging persistence/dispatch/consumer; payment recovery queues/inbox; migrations messaging/payment.

## Dependencies

HARD: MESSAGING-RELIABILITY-001; DECISION: PEND-TECH-006 para Refund-specific semantics.

## Blocking Conditions

`PEND-TECH-010` decidiu a matriz de boundaries e o predecessor HARD `MESSAGING-RELIABILITY-001` está DONE. A Task permanece BLOCKED pelas políticas de claim/lease específicas de Refund em `PEND-TECH-006` no escopo canônico atual. A decisão e a matriz não implementam as primitivas.

## Implementation Notes

Não generalizar se requisitos de ordering/lease diferirem; registrar variação explícita.

## Security Considerations

Payload validation, least privilege transport and poison-message handling.

## Concurrency / Idempotency Considerations

Claims concorrentes, lease expiry, duplicate delivery and restart are core.

## Data / Migration Impact

POSSIBLE/REQUIRED: additive constraints/indexes; nunca editar migrations aplicadas.

## API Impact

NONE.

## Observability Impact

Age, retry, lease, DLQ e stuck work metrics.

## Testing Expectations

Persistence, concurrency, idempotency, crash/restart and fault injection.

## Acceptance Criteria

- [ ] Só um worker detém claim válido
- [ ] Lease expirada é recuperável
- [ ] Redelivery não duplica efeito
- [ ] Falha permanente vai ao path aprovado.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Concurrency/restart tests e records de state transition.

## Handoff Notes

Confirmar SQL outbox/inbox diretamente por TD-003.

