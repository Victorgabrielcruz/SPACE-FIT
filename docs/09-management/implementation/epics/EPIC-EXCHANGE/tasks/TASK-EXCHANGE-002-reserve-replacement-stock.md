# TASK-EXCHANGE-002 — Reservar estoque de reposição concorrentemente

## Status

BLOCKED

## Priority

CRITICAL

## Parent Epic

EPIC-EXCHANGE

## Objective

Solicitar e manter reserva causal de estoque para itens de reposição sem overselling.

## Why

BR-020-022 exigem disponibilidade/consistência; Catalog é autoridade de Stock.

## Current State

NOT IMPLEMENTED.

## Target State

Exchange referencia reserva Catalog aprovada, concorrente e compensável.

## Scope

Port/contract de reserva, causal key, integração Catalog, handling de indisponibilidade e testes concorrentes.

## Out of Scope

Alterar estoque diretamente no módulo Exchange ou escolher lock policy pendente.

## Traceability

FR-006/009; NFR-002/004/006/013; BR-020-022; UC-006/009; ADR-003/004; PEND-TECH-009/010; CONF-006/007; RISK-ARCH-001.

## Likely Affected Components

Exchange service; Catalog InventoryApplicationService/StockReservation/StockMovement; messaging.

## Dependencies

HARD: EXCHANGE-001 e STOCK-COMPENSATION-001; DECISION: PEND-TECH-009/010.

## Blocking Conditions

009/010 DECIDED; EXCHANGE-001 e STOCK-COMPENSATION-001 não DONE. AC reserva concorrente e causa exige seus contratos/persistência.

## Implementation Notes

Catalog owns reservation and compensation; Exchange stores reference/result.

## Security Considerations

Itens/quantidades derivados do processo autorizado.

## Concurrency / Idempotency Considerations

Test reserve×reserve, retry, expiry/recovery conforme decisões existentes; sem inventar TTL.

## Data / Migration Impact

POSSIBLE em Exchange/Catalog.

## API Impact

NONE/POSSIBLE status projection.

## Observability Impact

Reserva aceita/rejeitada/aging e correlação.

## Testing Expectations

Integration, concurrency, idempotency, failure/retry.

## Acceptance Criteria

- [ ] Sem overselling sob concorrência.
- [ ] Retry não cria reserva extra.
- [ ] Exchange não escreve estoque diretamente.
- [ ] Falha fica recuperável/observável.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Testes concorrentes e registros causais Catalog↔Exchange.

## Handoff Notes

Comece pelo Epic pai e pelas fontes em Traceability; confirme o estado atual diretamente no repositório e não resolva PENDs por suposição.


## Reconciliação owner — 2026-10-27

PEND-TECH-008/009 DECIDED; formulações anteriores de pendência desses dois IDs são históricas. [Decisão canônica](../../../../decisions/owner-completion-lock-coordination-2026-10-27.md). Permanecem HARDs e demais PENDs/gates da Task, incluindo 004–007 quando aplicáveis; decisão não prova implementação.

## Reavaliação do backlog — 2026-10-27

Classificação A/E. 009/010 DECIDED; EXCHANGE-001 e STOCK-COMPENSATION-001 não DONE. AC reserva concorrente e causa exige seus contratos/persistência. [Checkpoint e evidência](../../../../../../support/assessments/audit/pending-backlog-checkpoint-2026-10-27.md). Escopo, AC e DoD preservados; nenhuma Sprint atribuída e nenhuma implementação realizada.
