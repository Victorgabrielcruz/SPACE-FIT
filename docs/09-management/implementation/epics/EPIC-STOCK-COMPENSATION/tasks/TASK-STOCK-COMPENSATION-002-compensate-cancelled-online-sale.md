# TASK-STOCK-COMPENSATION-002 — Compensar venda online cancelada exatamente uma vez

## Status

DONE

## Priority

CRITICAL

## Parent Epic

EPIC-STOCK-COMPENSATION

## Objective

Expose Catalog boundary that records one ONLINE_SALE_REVERSAL per eligible Cancellation.

## Why

Cancellation must restore stock once without Order owning stock.

## Current State

Sprint14: boundary interno implementado localmente; dez testes reais de compensação e regressão668/167 aprovados; review AGENT-17 concluída tecnicamente em 2026-11-06; remoto não verificado. Estado inicial NOT IMPLEMENTED preservado no plano.

## Target State

Authorized cancellation cause yields exact compensation; retry/replay returns same outcome.

## Scope

Module API/command, cause identity, locks, reservation/sale references, transaction and event/result.

## Out of Scope

Create Cancellation process, execute Refund or use generic RETURN.

## Traceability

FR-002/013; NFR-001/002/004/005/013; BR-005/006/027; UC-003/010; ADR-003/004; SEC-WO-001; CONF-002/006; RISK-FIN-001/004.

## Likely Affected Components

CatalogModuleApi or dedicated port; InventoryApplicationService; StockRepository; movements/reservations.

## Dependencies

HARD: STOCK-COMPENSATION-001, ORDER-ALIGNMENT-001/002, CANCELLATION-002; DECISION: PEND-TECH-009/010.

## Blocking Conditions

STOCK-COMPENSATION-001, ORDER-ALIGNMENT-001/002 e CANCELLATION-002 DONE localmente; PEND-TECH-009/010 DECIDED. Sem blocker decisório/HARD aberto para este boundary. Sprint14 aceita tecnicamente em review separada; sincronização remota não executada.

## Implementation Notes

Catalog validates cause reference, not client-supplied quantity/value.

## Security Considerations

Only authorized module command; no cross-user/admin forging.

## Concurrency / Idempotency Considerations

cancel×cancel/replay and concurrent stock updates; one movement per cause.

## Data / Migration Impact

Sem migration nova; constraints causais/original e append-only da Task001 reutilizadas e verificadas diretamente.

## API Impact

NONE public; internal API REQUIRED.

## Observability Impact

Count/rejected duplicate/reconciliation signal.

## Testing Expectations

Integration, persistence, concurrency, idempotency and rollback.

## Acceptance Criteria

- [x] One cause creates one reversal
- [x] Retry returns stable outcome
- [x] Unauthorized/invalid cause rejected
- [x] Rollback preserves stock/ledger.

## Definition of Done

- [x] Escopo aprovado implementado sem ampliar decisões pendentes.
- [x] Critérios de aceite e testes aplicáveis aprovados.
- [x] Migrations, contratos e segurança validados quando aplicável.
- [x] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [x] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Concurrency tests and ledger evidence.

## Handoff Notes

Order owns cancellation; Catalog owns movement.


## Reconciliação owner — 2026-10-27

PEND-TECH-008/009 DECIDED; formulações anteriores de pendência desses dois IDs são históricas. [Decisão canônica](../../../../decisions/owner-completion-lock-coordination-2026-10-27.md). Permanecem HARDs e demais PENDs/gates da Task, incluindo 004–007 quando aplicáveis; decisão não prova implementação.

## Phase 17 da Sprint 13 — reavaliação, 2026-11-05

BLOCKED → READY após verificação individual dos predecessores e decisões. [Review](../../../../../../support/evidence/testing/phase-17-sprint-13-2026-11-05.md). Não antecipa consumidores de Return/Refund, não implementa compensação e não fecha gates; estado remoto não verificado.


## Sprint 14 — execução local, 2026-11-05

Boundary Catalog valida causa confirmada via authority real Order, deriva reserva/vendas/itens/ator, bloqueia Order antes dos estoques ordenados e grava reversões físicas+ledger atomicamente. Sem endpoint público, objeto autorizado fornecido pelo chamador, evento novo ou consumer003. Resultado persistido é estável; stockSatisfied/Completion não são atualizados neste boundary.

Quatro AC e cinco itens técnicos de DoD comprovados na [evidência](../../../../../../support/evidence/testing/sprint-14-stock-compensation.md). Regresso final668/167 PASS,zero failures/errors/skips,exit0 com propriedade efêmera `spring.datasource.hikari.connection-timeout=1000` somente no comando de teste. Erros iniciais e BUG-TEST-001 OPEN preservados. Graphify exit0,SQL sem parser/revisado diretamente,sem migration nova. Sem commit/sincronização GitHub/release. Status REVIEW aguarda AGENT-17; não é DONE remoto.

## Phase 17 — aceite técnico local, 2026-11-06

DONE: quatro AC/cinco DoD atendidos após review separada. [Review](../../../../../../support/evidence/testing/phase-17-sprint-14-2026-11-06.md); oito hashes14/onze hashes13 conferem e XMLs668/167 sem falhas/erros/skips. Exit0 pertence ao comando com timeout Hikari1s efêmero, não a alegação de execução vanilla verde. BUG-TEST-001 OPEN e tracking remoto PENDING/NOT VERIFIED; RELEASE NOT READY.
