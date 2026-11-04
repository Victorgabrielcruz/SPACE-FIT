# TASK-STOCK-COMPENSATION-001 — Introduzir movimentos causais de estoque e compatibilidade

## Status

DONE

## Priority

CRITICAL

## Parent Epic

EPIC-STOCK-COMPENSATION

## Objective

Add ONLINE_SALE_REVERSAL and EXCHANGE_FULFILLMENT and constrain RETURN to approved causes.

## Why

Current ledger has ONLINE_SALE/RETURN; causal types/references absent.

## Current State

Sprint 12: fundação implementada, quatro AC e cinco DoD verificados; efeitos e consumidores continuam fora do escopo.

## Target State

Movement types and references represent approved causes without invalidating history.

## Scope

Domain enum/reference, persistence mapping, additive migration/constraints, admin API restriction and compatibility.

## Out of Scope

Implement consumers, edit applied migration or allow generic admin creation of protected types.

## Traceability

FR-002/005/006/013; NFR-001/002/004/005/013; BR-005/006/017/020-022; ADR-003; CONF-006; SEC-WO-001; TD-003.

## Likely Affected Components

StockMovementType/StockMovement/StockReference; CatalogPersistenceMapper; InventoryApplicationService; catalog migrations/API.

## Dependencies

INPUT APROVADO: ADR-003, Phase 6 §1/3/4 e BR-006/017/020–022. PEND-TECH-009 DECIDED. PEND-TECH-007 pertence aos consumidores de inspeção/resolução, não aos tipos/referências/proteção da API genérica desta Task.

## Blocking Conditions

Sprint 12: fundação implementada, quatro AC e cinco DoD verificados; efeitos e consumidores continuam fora do escopo.

## Implementation Notes

Protected causal movements should be invoked via module boundary, not generic admin DTO.

## Security Considerations

Authorization, causal reference integrity and audit.

## Concurrency / Idempotency Considerations

Chave/constraint causal única; PEND-TECH-009 DECIDED rege a ordem de locks necessários. Consumidores validam a resolução autorizada sem permitir criação arbitrária pela API genérica.

## Data / Migration Impact

REQUIRED: additive enum/constraint/index/reference migration.

## API Impact

POSSIBLE/REQUIRED to prevent generic admin misuse; TD-002.

## Observability Impact

Movement cause/outcome metrics without customer PII.

## Testing Expectations

Domain, migration, API authorization, compatibility and duplicate tests.

## Acceptance Criteria

- [x] New types persist/map correctly
- [x] Protected movement requires cause
- [x] Historical ledger remains readable
- [x] Generic API cannot forge causal effect.

## Definition of Done

- [x] Escopo aprovado implementado sem ampliar decisões pendentes.
- [x] Critérios de aceite e testes aplicáveis aprovados.
- [x] Migrations, contratos e segurança validados quando aplicável.
- [x] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [x] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Migration/domain/API tests and direct SQL review.

## Handoff Notes

CONF-006 is baseline; inspect all Catalog migrations directly.


## Reconciliação owner — 2026-10-27

PEND-TECH-008/009 DECIDED; formulações anteriores de pendência desses dois IDs são históricas. [Decisão canônica](../../../../decisions/owner-completion-lock-coordination-2026-10-27.md). Permanecem HARDs e demais PENDs/gates da Task, incluindo 004–007 quando aplicáveis; decisão não prova implementação.

## Reavaliação do backlog — 2026-10-27

Classificação A/B/G. ADR003/Phase6§1/3/4 e BR006/017/020–022 já definem tipos, causas e proteção da API genérica. 009 DECIDED. Escopo não executa inspeção/resolução de Return; quatro AC de mapping/causa/histórico/proteção são implementáveis integralmente sem decidir PEND007. [Checkpoint e evidência](../../../../../../support/assessments/audit/pending-backlog-checkpoint-2026-10-27.md). Escopo, AC e DoD preservados; nenhuma Sprint atribuída e nenhuma implementação realizada.

## Sprint 12 — reconciliação, 2026-11-04

Sprint 12: fundação implementada, quatro AC e cinco DoD verificados; efeitos e consumidores continuam fora do escopo. [Evidência AC/DoD e validações](../../../../../../support/evidence/testing/sprint-12-foundations.md). [Sprint 12](../../../../sprints/sprint-12.md). Anotações anteriores sem implementação são históricas. RELEASE NOT READY; Phase 18 não executada.
