# TASK-ORDER-ALIGNMENT-001 — Evoluir o lifecycle persistente canônico de Order

## Status

READY

## Priority

CRITICAL

## Parent Epic

EPIC-ORDER-ALIGNMENT

## Objective

Introduzir IN_PREPARATION, SHIPPED e DELIVERED com timestamps/ator e compatibilidade.

## Why

Order atual termina em PAID/CANCELLED; CONF-001 bloqueia fulfillment/pós-venda.

## Current State

PARTIALLY IMPLEMENTED / CONFLICTING.

## Target State

Payment approval inicia IN_PREPARATION e histórico canônico persiste sem destruir legado.

## Scope

Modelo, store/entity, migration aditiva, mapping, constraints e compatibility/backfill plan.

## Out of Scope

Cancellation/Return, pickup code, editar migration aplicada ou escolher policy jurídica.

## Traceability

FR-001; NFR-002/004/005/013; BR-001/003/004/032; UC-001; ADR-001; CONF-001; TD-003; EPIC-ORDER-ALIGNMENT.

## Likely Affected Components

CheckoutOrderView/Store/JdbcCheckoutOrderStore; migrations Order; OrderPaymentEventService.

## Dependencies

SOFT: Payment approved event; QUALITY-GATE.

## Blocking Conditions

Nenhum PEND técnico; inventário pode revelar dados não mapeáveis a registrar.

## Implementation Notes

Inspecionar SQL; pickup/ticket legacy fora do MVP.

## Security Considerations

Server authority, actor audit e ownership.

## Concurrency / Idempotency Considerations

Controlar transições conflitantes; lock order global só nos fluxos cross-aggregate.

## Data / Migration Impact

REQUIRED: migration compatível, constraints, backfill/rollback.

## API Impact

POSSIBLE; Task 005 consolida.

## Observability Impact

Audit transition com correlation.

## Testing Expectations

Domain, migration, persistence, transition e compatibility.

## Acceptance Criteria

- [ ] Estados/timestamps representáveis
- [ ] Dados existentes têm estratégia
- [ ] Payment inicia estado correto
- [ ] Transições inválidas rejeitadas.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Migration PostgreSQL e tests de domínio/persistência.

## Handoff Notes

Usar ADR-001/CONF-001 e SQL direto.

