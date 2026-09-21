# TASK-ORDER-ALIGNMENT-003 — Remover delivery_fee da autoridade financeira com compatibilidade

## Status

READY

## Priority

CRITICAL

## Parent Epic

EPIC-ORDER-ALIGNMENT

## Objective

Alinhar subtotal/total/Payment/Refund para excluir custo externo de entrega.

## Why

CONF-003 confirma schema/API/frontend cobrando delivery_fee contra ADR-005.

## Current State

CONFLICTING.

## Target State

Novos valores server-side incluem só itens elegíveis; legado continua interpretável.

## Scope

Impact analysis, migration strategy, checkout calculation, Payment command, projections/frontend e regression.

## Out of Scope

Automatizar frete, apagar coluna diretamente ou decidir acordo jurídico.

## Traceability

FR-003/012; NFR-004/006/011/013; BR-024/025; UC-002/007; ADR-005; CONF-003; TD-003.

## Likely Affected Components

OrderCheckoutApplicationService, CheckoutController, order/payment DTOs, migration Order, storefront views.

## Dependencies

SOFT: ORDER-ALIGNMENT-001; EXTERNAL RELEASE: PEND-LEGAL-001/002.

## Blocking Conditions

Nenhum para analysis; release depende external validation.

## Implementation Notes

Frontend nunca é autoridade; preservar histórico.

## Security Considerations

Evitar tampering e excluir custo externo do refundable amount.

## Concurrency / Idempotency Considerations

Checkout retry deriva mesmo valor.

## Data / Migration Impact

REQUIRED: compat migration/backfill/deprecation; não editar aplicada.

## API Impact

REQUIRED: deliveryFee/total e consumer compatibility.

## Observability Impact

Detectar mismatches legados sem PII.

## Testing Expectations

Calculation, API, migration, frontend e tampering.

## Acceptance Criteria

- [ ] Novos cálculos excluem entrega
- [ ] Histórico interpretável
- [ ] Cliente não altera charge
- [ ] Compatibilidade testada.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Migration/API/frontend tests e cálculo before/after.

## Handoff Notes

Começar por CONF-003 e migration V202609131300.

