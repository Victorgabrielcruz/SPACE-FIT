# TASK-ORDER-ALIGNMENT-002 — Implementar transições autorizadas de envio e entrega

## Status

DONE

## Priority

CRITICAL

## Parent Epic

EPIC-ORDER-ALIGNMENT

## Objective

Permitir owner autorizado marcar SHIPPED/DELIVERED com integridade e eventos.

## Why

FR-001 exige ator, estados e acompanhamento; commands não existem.

## Current State

IMPLEMENTED — backend fulfillment, own-order timestamps, immutable audit and internal facts. [Execution evidence](../../../../../../support/evidence/testing/task-order-alignment-002-2026-09-30.md). UI/consumers finais e Cancellation continuam em Tasks próprias.

## Target State

Só ator autorizado transita ordem válida; cliente proprietário consulta; SHIPPED/CANCELLED são exclusivos.

## Scope

Commands/API, authorization, ownership, locking, timestamps, events e audit.

## Out of Scope

Cancellation, logistics automation ou carrier integration.

## Traceability

FR-001; NFR-001/002/004/005/013; BR-001/003/004/032; UC-001; ADR-001/004; CONF-001/002; RISK-FIN-004.

## Likely Affected Components

Order application/api/store; Identity actor/method security; order events.

## Dependencies

HARD: ORDER-ALIGNMENT-001; ARCH: MESSAGING-RELIABILITY-001.

## Blocking Conditions

`PEND-TECH-010` DECIDED e predecessores DONE. Sprint 7 comprovou autorização granular, locking PostgreSQL, audit imutável, retry e publicação única. Nenhum PEND foi decidido nesta Task; PEND-TECH-009 permanece para coordenação global de Cancellation e integração final.

## Implementation Notes

Cancel×ship final é validado com Cancellation.

## Security Considerations

Owner privilege, customer ownership, IDOR/BOLA e mass assignment.

## Concurrency / Idempotency Considerations

Lock/version; @Transactional sozinho não resolve.

## Data / Migration Impact

POSSIBLE além da Task 001 para audit/event.

## API Impact

REQUIRED: admin transition e customer projection.

## Observability Impact

Audit actor/time/result e rejected conflicts.

## Testing Expectations

Unit, API authorization, persistence e cancel×ship concurrency.

## Acceptance Criteria

- [x] Unauthorized não transita
- [x] Retry tem comportamento definido
- [x] History imutável
- [x] Evento usa um mecanismo.

## Definition of Done

- [x] Escopo aprovado implementado sem ampliar decisões pendentes.
- [x] Critérios de aceite e testes aplicáveis aprovados.
- [x] Migrations, contratos e segurança validados quando aplicável.
- [x] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [x] Evidência preservada e nenhum blocker oculto.

## Evidence Required

API/security/concurrency tests e event evidence.

## Handoff Notes

Não implementar Cancellation dentro de Order.


## Reconciliação owner — 2026-10-27

PEND-TECH-008/009 DECIDED; formulações anteriores de pendência desses dois IDs são históricas. [Decisão canônica](../../../../decisions/owner-completion-lock-coordination-2026-10-27.md). Permanecem HARDs e demais PENDs/gates da Task, incluindo 004–007 quando aplicáveis; decisão não prova implementação.
