# TASK-CANCELLATION-002 — Garantir decisão atômica cancel × ship

## Status

READY

## Priority

CRITICAL

## Parent Epic

EPIC-CANCELLATION

## Objective

Implementar a transição mutuamente exclusiva entre Cancellation elegível e `SHIPPED`.

## Why

BR-002-007 e SEC-WO-001 proíbem `CANCELLED` coexistente ou posterior a `SHIPPED`.

## Current State

NOT IMPLEMENTED; não há lock/versionamento do processo canônico nem testes de corrida.

## Target State

Apenas uma decisão vence; estado, processo e causa dos efeitos são gravados atomicamente.

## Scope

Guards de estado, boundary transacional, estratégia aprovada de concorrência, retry seguro e testes cancel×ship/cancel×cancel.

## Out of Scope

Executar efeitos financeiros, estoque ou Notification.

## Traceability

FR-002/013; NFR-002/004/006/013; BR-002-007/027; UC-003; ADR-001/004; PEND-TECH-009; CONF-002; SEC-WO-001; RISK-FIN-004.

## Likely Affected Components

Order aggregate/application services/repositories; Cancellation process; fulfillment transition.

## Dependencies

HARD: CANCELLATION-001 e ORDER-ALIGNMENT-002. DECISION: PEND-TECH-009.

## Blocking Conditions

CANCELLATION-001 e ORDER-ALIGNMENT-002 DONE; PEND-TECH-009 DECIDED. READY para decisão atômica, sem implementação nem Sprint futura atribuída.

## Implementation Notes

`@Transactional` isolado não prova exclusão mútua; usar apenas mecanismo aprovado.

## Security Considerations

Autorização é reavaliada na transição; falha deve ser segura e não vazar pedido alheio.

## Concurrency / Idempotency Considerations

Obrigatório testar cancel×ship, cancel×cancel, retry e rollback.

## Data / Migration Impact

POSSIBLE: coluna de versão/constraints conforme decisão.

## API Impact

POSSIBLE: erro de conflito coerente com contrato canônico.

## Observability Impact

Métrica/audit para conflitos e decisão vencedora.

## Testing Expectations

Integration, persistence, API, concurrency e fault injection.

## Acceptance Criteria

- [ ] Nunca existe estado final CANCELLED e SHIPPED para a mesma decisão.
- [ ] Corridas produzem um vencedor observável e um resultado seguro.
- [ ] Retry não duplica processo nem causas.
- [ ] Rollback não deixa estado parcial.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Testes concorrentes reproduzíveis e evidência transacional.

## Handoff Notes

Comece pelo Epic pai e pelas fontes em Traceability; confirme o estado atual diretamente no repositório e não resolva PENDs por suposição.


## Reconciliação owner — 2026-10-27

PEND-TECH-008/009 DECIDED; formulações anteriores de pendência desses dois IDs são históricas. [Decisão canônica](../../../../decisions/owner-completion-lock-coordination-2026-10-27.md). Permanecem HARDs e demais PENDs/gates da Task, incluindo 004–007 quando aplicáveis; decisão não prova implementação.

## Sprint 12 — reconciliação, 2026-11-04

CANCELLATION-001 e ORDER-ALIGNMENT-002 DONE; PEND-TECH-009 DECIDED. READY para decisão atômica, sem implementação nem Sprint futura atribuída. [Evidência AC/DoD e validações](../../../../../../support/evidence/testing/sprint-12-foundations.md). [Sprint 12](../../../../sprints/sprint-12.md). Anotações anteriores sem implementação são históricas. RELEASE NOT READY; Phase 18 não executada.
