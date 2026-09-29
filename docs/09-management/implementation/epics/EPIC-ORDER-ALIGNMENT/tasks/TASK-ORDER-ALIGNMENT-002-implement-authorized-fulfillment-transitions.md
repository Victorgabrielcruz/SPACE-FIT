# TASK-ORDER-ALIGNMENT-002 — Implementar transições autorizadas de envio e entrega

## Status

READY WITH OPEN DEPENDENCIES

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

`PEND-TECH-010` decidiu o boundary interno; para cumprir o AC de publicação ainda é necessária a matriz/evidência formal de `MESSAGING-RELIABILITY-001`, que não está DONE. Core transitions são analisáveis, mas o DoD completo continua com dependência arquitetural aberta.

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

