# TASK-CANCELLATION-003 — Originar efeitos causais de Cancellation

## Status

BLOCKED

## Priority

CRITICAL

## Parent Epic

EPIC-CANCELLATION

## Objective

Publicar/persistir causas idempotentes para Refund, compensação de estoque e Notification após cancelamento aceito.

## Why

FR-013 e BR-027 exigem efeitos distintos sem transferir autoridades de Payment, Catalog ou Notification para Order.

## Current State

NOT IMPLEMENTED.

## Target State

Uma Cancellation aceita origina uma vez cada obrigação aplicável, com correlação rastreável e falhas isoladas.

## Scope

Contratos/eventos causais, chaves idempotentes, persist-first/outbox conforme decisão e integração com consumidores.

## Out of Scope

Executar Refund, movimentar estoque ou enviar comunicação dentro de Order.

## Traceability

FR-002/007/009/013; NFR-004/006/007/013; BR-006/007/009/027; UC-003/009/010; ADR-001-004; PEND-TECH-010; CONF-005/006/011; SEC-WO-001; RISK-FIN-002/003/005; RISK-ARCH-001.

## Likely Affected Components

Cancellation application service; event contracts; Modulith/event registry/outbox; Payment, Catalog e Notification ports.

## Dependencies

HARD: CANCELLATION-002, REFUND-004, STOCK-COMPENSATION-002, NOTIFICATION-001; ARCHITECTURAL: MESSAGING-RELIABILITY-001/003.

## Blocking Conditions

010, matriz, CANCELLATION-002 e STOCK-COMPENSATION-002 DONE localmente; HARD REFUND-004, NOTIFICATION-001 e primitives de mensageria ainda abertos. AC origem única exige contratos/consumidores reais.

## Implementation Notes

Notification failure não desfaz Cancellation; causa não equivale a efeito concluído.

## Security Considerations

Payload mínimo, sem autoridade financeira oriunda do frontend; correlação auditável.

## Concurrency / Idempotency Considerations

Unique causal keys e duplicate suppression em producer/consumers.

## Data / Migration Impact

POSSIBLE: outbox/event registry e referências causais.

## API Impact

NONE.

## Observability Impact

Métricas por obrigação criada, duplicata suprimida e entrega pendente/falha.

## Testing Expectations

Integration, idempotency, retry, duplicate delivery e consumer-contract.

## Acceptance Criteria

- [ ] Cada obrigação aplicável é originada uma única vez.
- [ ] Falha de um consumidor não desfaz a decisão de Cancellation.
- [ ] Payload preserva autoridade do domínio consumidor.
- [ ] Correlação permite reconciliar causa e efeitos.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Testes integrados/retry e registros causais consultáveis.

## Handoff Notes

Comece pelo Epic pai e pelas fontes em Traceability; confirme o estado atual diretamente no repositório e não resolva PENDs por suposição.


## Reavaliação do backlog — 2026-10-27

Classificação A/E/G. 010 e matriz DONE; HARD CANCELLATION-002, REFUND-004, STOCK-COMPENSATION-002, NOTIFICATION-001 e primitives de mensageria ainda abertos. AC origem única exige contratos/consumidores reais. [Checkpoint e evidência](../../../../../../support/assessments/audit/pending-backlog-checkpoint-2026-10-27.md). Escopo, AC e DoD preservados; nenhuma Sprint atribuída e nenhuma implementação realizada.

## Phase 17 da Sprint 13 — dependência satisfeita, 2026-11-05

CANCELLATION-002 DONE localmente; permanecem os demais HARDs acima. BLOCKED, sem alteração de AC/DoD ou Sprint atribuída. [Review](../../../../../../support/evidence/testing/phase-17-sprint-13-2026-11-05.md).

## Phase 17 da Sprint 14 — dependência satisfeita, 2026-11-06

STOCK-COMPENSATION-002 DONE localmente. Permanecem Refund004, Notification001 e primitives Messaging003; BLOCKED, sem promoção ou mudança de AC/DoD. [Review](../../../../../../support/evidence/testing/phase-17-sprint-14-2026-11-06.md).
