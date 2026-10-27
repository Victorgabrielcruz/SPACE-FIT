# TASK-EXCHANGE-003 — Cumprir Exchange exatamente uma vez

## Status

BLOCKED

## Priority

CRITICAL

## Parent Epic

EPIC-EXCHANGE

## Objective

Confirmar fulfillment e baixa causal de estoque uma única vez.

## Why

SEC-WO-001/NFRs exigem evitar efeitos duplicados sob retry, replay e concorrência.

## Current State

NOT IMPLEMENTED.

## Target State

Somente Exchange autorizado/reservado avança; baixa e estado possuem correlação/idempotência.

## Scope

Transition guards, Catalog confirmation, duplicate suppression, compensation on safe failure e audit.

## Out of Scope

Logística de transporte ou redefinir política de Exchange.

## Traceability

FR-006/009; NFR-002/004/006/007/013; BR-020-022; UC-006/009; ADR-003/004; PEND-TECH-009/010; CONF-006; SEC-WO-001; RISK-FIN-003/004.

## Likely Affected Components

Exchange aggregate/service; Catalog StockMovement/Reservation; messaging/outbox.

## Dependencies

HARD: EXCHANGE-002 e STOCK-COMPENSATION-004; ARCH: MESSAGING-RELIABILITY-003.

## Blocking Conditions

Blocked até reserva e movimentos causais.

## Implementation Notes

Não confundir confirmação comercial com transporte físico não automatizado.

## Security Considerations

Authorized transition and immutable causal audit.

## Concurrency / Idempotency Considerations

Fulfill×fulfill/retry/replay/out-of-order devem produzir efeito único.

## Data / Migration Impact

POSSIBLE: fulfillment key/status/version.

## API Impact

POSSIBLE admin command/status.

## Observability Impact

Duplicate suppression, stuck fulfillment, compensation.

## Testing Expectations

Concurrency, idempotency, integration, restart/fault injection.

## Acceptance Criteria

- [ ] Fulfillment válido reduz estoque uma vez.
- [ ] Duplicatas/retries não repetem baixa.
- [ ] Falha parcial é detectável e reconciliável.
- [ ] Transições inválidas são rejeitadas.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Testes de efeito único e trilha Exchange↔Stock.

## Handoff Notes

Comece pelo Epic pai e pelas fontes em Traceability; confirme o estado atual diretamente no repositório e não resolva PENDs por suposição.


## Reconciliação owner — 2026-10-27

PEND-TECH-008/009 DECIDED; formulações anteriores de pendência desses dois IDs são históricas. [Decisão canônica](../../../../decisions/owner-completion-lock-coordination-2026-10-27.md). Permanecem HARDs e demais PENDs/gates da Task, incluindo 004–007 quando aplicáveis; decisão não prova implementação.
