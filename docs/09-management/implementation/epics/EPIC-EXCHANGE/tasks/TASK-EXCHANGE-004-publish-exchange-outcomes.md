# TASK-EXCHANGE-004 — Publicar e reconciliar resultados de Exchange

## Status

BLOCKED

## Priority

HIGH

## Parent Epic

EPIC-EXCHANGE

## Objective

Emitir resultados duráveis para Notification/Completion e permitir recovery do processo.

## Why

FR-009/013 e NFR-007 exigem comunicação e operabilidade sem acoplar authorities.

## Current State

NOT IMPLEMENTED.

## Target State

Outcomes são publicados idempotentemente, notificados e reconciliados; Completion consome evidência quando aplicável.

## Scope

Outcome contracts, publication, projection, retry/recovery e integração Notification/Completion.

## Out of Scope

Implementar Notification ou tornar Completion fonte de verdade.

## Traceability

FR-006/009/013; NFR-004/006/007/009/013; BR-022/027; UC-006/009/010; ADR-003/004/007; PEND-TECH-008/010; CONF-006/011; RISK-OPS-001.

## Likely Affected Components

Exchange events; Messaging; Notification; Completion; Operations.

## Dependencies

HARD: EXCHANGE-003, NOTIFICATION-002, MESSAGING-RELIABILITY-003/004; CONDITIONAL: COMPLETION-002.

## Blocking Conditions

Blocked até contracts e publication boundary.

## Implementation Notes

Notification failure não retroage fulfillment.

## Security Considerations

Payload minimal and authorized projection.

## Concurrency / Idempotency Considerations

Duplicate/out-of-order/restart safe.

## Data / Migration Impact

POSSIBLE event/outcome checkpoints.

## API Impact

POSSIBLE status projection.

## Observability Impact

Outcome aging, delivery, recovery/reconciliation.

## Testing Expectations

Integration, duplicate, restart, failure isolation e reconciliation.

## Acceptance Criteria

- [ ] Outcome único é correlacionável.
- [ ] Falha de Notification não desfaz Exchange.
- [ ] Recovery não duplica efeitos.
- [ ] Completion só usa evidência aprovada.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Testes de publication/recovery e métricas demonstradas.

## Handoff Notes

Comece pelo Epic pai e pelas fontes em Traceability; confirme o estado atual diretamente no repositório e não resolva PENDs por suposição.


## Reconciliação owner — 2026-10-27

PEND-TECH-008/009 DECIDED; formulações anteriores de pendência desses dois IDs são históricas. [Decisão canônica](../../../../decisions/owner-completion-lock-coordination-2026-10-27.md). Permanecem HARDs e demais PENDs/gates da Task, incluindo 004–007 quando aplicáveis; decisão não prova implementação.
