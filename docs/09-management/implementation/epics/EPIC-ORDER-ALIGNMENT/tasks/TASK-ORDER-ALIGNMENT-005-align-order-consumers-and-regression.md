# TASK-ORDER-ALIGNMENT-005 — Alinhar consumidores e validar regressão integrada de Order

## Status

DONE — Sprint 9, 2026-09-30

## Priority

HIGH

## Parent Epic

EPIC-ORDER-ALIGNMENT

## Objective

Atualizar APIs, frontend, events e docs para lifecycle/financial contract final.

## Why

Order changes afetam checkout, Payment e projections.

## Current State

CONFIRMED: APIs/consumidores canônicos e adapters legados explícitos, com regressão integrada. Dashboard administrativo permanece demonstrativo, sem integração backend Order nova; consumidores produtivos Notification/Reporting não são inventados.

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

Predecessores 001–004 e MESSAGING-RELIABILITY-001 DONE após Sprint 8; promovida legitimamente e committed na Sprint 9. Nenhum blocker técnico próprio restante; PENDs de pós-venda/segurança/infra e jurídico de release permanecem nas Tasks respectivas.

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

- [x] Nenhum consumidor ativo usa legado sem adapter: PAID histórico em Order/payment view; resumo demonstrativo admin tem tipo/adapter próprios, sem afirmar fulfillment.
- [x] Docs batem contrato: API, matriz de eventos e referências antigas classificadas.
- [x] Payment-to-delivery passa: PostgreSQL/Fake Payment, aceite histórico, total, audit, Registry e retries.
- [x] Security regressions passam: ownership/IDOR, comandos autorizados e suíte backend integral.

## Definition of Done

- [x] Escopo aprovado implementado sem ampliar decisões pendentes.
- [x] Critérios de aceite e testes aplicáveis aprovados: 633 backend; 17 frontend; typecheck storefront/admin; lint e UI local.
- [x] Contratos e segurança validados; migrations predecessoras cobertas pela regressão, sem migration nova.
- [x] Documentação/rastreabilidade atualizadas; Graphify atualizado e verificado na evidência/Phase 17.
- [x] Evidência preservada, limitações e gates explícitos.

## Evidence Required

Backend/frontend reports, contract snapshots e docs.

## Evidence

[Execução e validação da Sprint 9](../../../../../../support/evidence/testing/task-order-alignment-005-2026-09-30.md). Revisão independente em Phase 17 no plano da Sprint 9; GitHub #140/Project reconciliados após critérios verificados.

## Handoff Notes

Não absorver post-sale capabilities.
