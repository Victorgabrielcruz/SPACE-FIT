# TASK-STOCK-COMPENSATION-001 — Introduzir movimentos causais de estoque e compatibilidade

## Status

READY WITH OPEN DEPENDENCIES

## Priority

CRITICAL

## Parent Epic

EPIC-STOCK-COMPENSATION

## Objective

Add ONLINE_SALE_REVERSAL and EXCHANGE_FULFILLMENT and constrain RETURN to approved causes.

## Why

Current ledger has ONLINE_SALE/RETURN; causal types/references absent.

## Current State

PARTIALLY IMPLEMENTED / CONFLICTING.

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

DECISION: PEND-TECH-007 for Return resolution details; PEND-TECH-009 for cross-aggregate lock order.

## Blocking Conditions

PEND-TECH-009 DECIDED; autorização/resoluções finais de RETURN ainda dependem de PEND-TECH-007. Tipos conhecidos não bastam ao DoD integral.

## Implementation Notes

Protected causal movements should be invoked via module boundary, not generic admin DTO.

## Security Considerations

Authorization, causal reference integrity and audit.

## Concurrency / Idempotency Considerations

Unique causal key/constraint to prevent duplicate movement; exact lock order pending.

## Data / Migration Impact

REQUIRED: additive enum/constraint/index/reference migration.

## API Impact

POSSIBLE/REQUIRED to prevent generic admin misuse; TD-002.

## Observability Impact

Movement cause/outcome metrics without customer PII.

## Testing Expectations

Domain, migration, API authorization, compatibility and duplicate tests.

## Acceptance Criteria

- [ ] New types persist/map correctly
- [ ] Protected movement requires cause
- [ ] Historical ledger remains readable
- [ ] Generic API cannot forge causal effect.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Migration/domain/API tests and direct SQL review.

## Handoff Notes

CONF-006 is baseline; inspect all Catalog migrations directly.


## Reconciliação owner — 2026-10-27

PEND-TECH-008/009 DECIDED; formulações anteriores de pendência desses dois IDs são históricas. [Decisão canônica](../../../../decisions/owner-completion-lock-coordination-2026-10-27.md). Permanecem HARDs e demais PENDs/gates da Task, incluindo 004–007 quando aplicáveis; decisão não prova implementação.
