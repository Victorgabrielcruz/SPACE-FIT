# TASK-ORDER-ALIGNMENT-002 — Implementar transições autorizadas de envio e entrega

## Status

READY

## Priority

CRITICAL

## Parent Epic

EPIC-ORDER-ALIGNMENT

## Objective

Permitir owner autorizado marcar SHIPPED/DELIVERED com integridade e eventos.

## Why

FR-001 exige ator, estados e acompanhamento; commands não existem.

## Current State

NOT IMPLEMENTED sobre foundation atual.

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

`PEND-TECH-010` decidiu o boundary interno e `MESSAGING-RELIABILITY-001` concluiu a matriz/evidência formal; o predecessor HARD `ORDER-ALIGNMENT-001` também está DONE. Authorization, lifecycle, concorrência e publicação única pertencem à execução desta Task, ainda não iniciada. Nenhuma Sprint foi atribuída.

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

- [ ] Unauthorized não transita
- [ ] Retry tem comportamento definido
- [ ] History imutável
- [ ] Evento usa um mecanismo.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

API/security/concurrency tests e event evidence.

## Handoff Notes

Não implementar Cancellation dentro de Order.

