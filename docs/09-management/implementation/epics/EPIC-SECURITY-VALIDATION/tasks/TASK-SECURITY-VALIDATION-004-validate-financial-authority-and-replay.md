# TASK-SECURITY-VALIDATION-004 — Validar autoridade financeira, limites e replay

## Status

BLOCKED

## Priority

CRITICAL

## Parent Epic

EPIC-SECURITY-VALIDATION

## Objective

Produzir evidência de backend-authoritative amounts, ownership, refund limits e idempotência.

## Why

SEC-WO-001 é release blocker e fluxos Refund/Cancellation/Return ainda não existem.

## Current State

PARTIAL/NOT VALIDATED.

## Target State

Tampering/replay/concurrency não altera valores indevidos nem cria múltiplos efeitos financeiros.

## Scope

Checkout/payment tampering, cross-user payment/order, over-refund, refund replay, cancel×cancel, refund×refund/refund×webhook.

## Out of Scope

Validar provider oficial ou executar transações reais não autorizadas.

## Traceability

FR-002/003/007/008/012/013; NFR-001-007/013; BR-003-012/023-027; UC-002/003/007/010; ADR-001/002/004; PEND-TECH-004-006/009; SEC-WO-001; RISK-FIN-001-006.

## Likely Affected Components

Checkout/Order/Payment/Refund/Cancellation; idempotency/ledger; authorized test harness.

## Dependencies

HARD: REFUND-003-007, CANCELLATION-002-004, COMPLETION-003, QUALITY-GATE-004, staging.

## Blocking Conditions

Blocked até fluxo implementado e provider sandbox/staging autorizado.

## Implementation Notes

Valores esperados vêm de fontes canônicas/backend, nunca do cliente.

## Security Considerations

Cobrir tampering, ownership, over-refund, replay e error leakage.

## Concurrency / Idempotency Considerations

refund×refund, refund×webhook, cancel×cancel e rollback/fault.

## Data / Migration Impact

NONE além de dados sintéticos isolados.

## API Impact

NONE; valida contratos.

## Observability Impact

Correlações e sinais financeiros sem PAN/secrets/PII.

## Testing Expectations

Adversarial, API, concurrency, idempotency, fault injection e reconciliation.

## Acceptance Criteria

- [ ] Tampering não governa valores.
- [ ] Refund não excede elegível.
- [ ] Uma operação lógica produz no máximo um efeito.
- [ ] Cross-user é negado e evidência é reproduzível.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Suites/execuções e relatório SEC-WO-001.

## Handoff Notes

Comece pelo Epic pai e pelas fontes em Traceability; confirme o estado atual diretamente no repositório e não resolva PENDs por suposição.

