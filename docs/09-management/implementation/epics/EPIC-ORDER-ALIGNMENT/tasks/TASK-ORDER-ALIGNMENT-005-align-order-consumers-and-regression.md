# TASK-ORDER-ALIGNMENT-005 — Alinhar consumidores e validar regressão integrada de Order

## Status

READY

## Priority

HIGH

## Parent Epic

EPIC-ORDER-ALIGNMENT

## Objective

Atualizar APIs, frontend, events e docs para lifecycle/financial contract final.

## Why

Order changes afetam checkout, Payment e projections.

## Current State

PARTIALLY IMPLEMENTED / CONFLICTING.

## Target State

Consumidores usam states/timestamps/totals/acceptance canônicos; legado adaptado explicitamente.

## Scope

DTOs/controllers/docs, frontend views, event contracts, compatibility adapters e regression.

## Out of Scope

Implementar Cancellation/Return/Refund ou planejar Sprint.

## Traceability

FR-001/003; NFR-001/004/005/013; UC-001/002; ADR-001/004/005; CONF-001/003; TD-002.

## Likely Affected Components

Order APIs; Payment integration; storefront api-client/orderPaymentView; docs API/events.

## Dependencies

HARD: ORDER-ALIGNMENT-001..004; ARCH: MESSAGING-RELIABILITY-001.

## Blocking Conditions

Predecessores 001–004 e MESSAGING-RELIABILITY-001 DONE após Sprint 8. READY por reconciliação técnica; sem novo requisito/decisão e sem Sprint atribuída nesta promoção.

## Implementation Notes

Sem silent response shape changes.

## Security Considerations

Ownership e financial authority regression.

## Concurrency / Idempotency Considerations

Duplicate Payment event/transition retry.

## Data / Migration Impact

NONE além das predecessor migrations.

## API Impact

REQUIRED.

## Observability Impact

Correlation checkout/payment/order.

## Testing Expectations

Backend E2E/API, frontend unit/integration, event contract e migration regression.

## Acceptance Criteria

- [ ] Nenhum consumidor ativo usa legado sem adapter
- [ ] Docs batem contrato
- [ ] Payment-to-delivery passa
- [ ] Security regressions passam.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Backend/frontend reports, contract snapshots e docs.

## Handoff Notes

Não absorver post-sale capabilities.

