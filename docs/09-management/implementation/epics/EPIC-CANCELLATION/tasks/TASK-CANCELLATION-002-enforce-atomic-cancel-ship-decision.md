# TASK-CANCELLATION-002 — Garantir decisão atômica cancel × ship

## Status

DONE

## Priority

CRITICAL

## Parent Epic

EPIC-CANCELLATION

## Objective

Implementar a transição mutuamente exclusiva entre Cancellation elegível e `SHIPPED`.

## Why

BR-002-007 e SEC-WO-001 proíbem `CANCELLED` coexistente ou posterior a `SHIPPED`.

## Current State

Sprint 13: implementação local da decisão/causa imutável e exclusão cancel×ship; 38 testes focais e regressão658/166 aprovados; review AGENT-17 concluída localmente; tracking remoto não verificado. Estado inicial NOT IMPLEMENTED preservado no histórico da Sprint.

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

CANCELLATION-001 e ORDER-ALIGNMENT-002 DONE; PEND-TECH-009 DECIDED. Entradas satisfeitas para decisão atômica; na Sprint 13 a implementação local foi aceita em review separada. Estado remoto não verificado.

## Implementation Notes

`@Transactional` isolado não prova exclusão mútua; usar apenas mecanismo aprovado.

## Security Considerations

Autorização é reavaliada na transição; falha deve ser segura e não vazar pedido alheio.

## Concurrency / Idempotency Considerations

Obrigatório testar cancel×ship, cancel×cancel, retry e rollback.

## Data / Migration Impact

Migration aditiva V202611051200: decisão causal imutável com FK/PK e índice de recuperação; histórico preservado.

## API Impact

POST /api/v1/orders/{orderId}/cancellation/confirmation; 202 para decisão local, 409 para estado incompatível, 404 uniforme para recurso alheio; não representa Completion.

## Observability Impact

Métrica/audit para conflitos e decisão vencedora.

## Testing Expectations

Integration, persistence, API, concurrency e fault injection.

## Acceptance Criteria

- [x] Nunca existe estado final CANCELLED e SHIPPED para a mesma decisão.
- [x] Corridas produzem um vencedor observável e um resultado seguro.
- [x] Retry não duplica processo nem causas.
- [x] Rollback não deixa estado parcial.

## Definition of Done

- [x] Escopo aprovado implementado sem ampliar decisões pendentes.
- [x] Critérios de aceite e testes aplicáveis aprovados.
- [x] Migrations, contratos e segurança validados quando aplicável.
- [x] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [x] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Testes concorrentes reproduzíveis e evidência transacional.

## Handoff Notes

Comece pelo Epic pai e pelas fontes em Traceability; confirme o estado atual diretamente no repositório e não resolva PENDs por suposição.


## Reconciliação owner — 2026-10-27

PEND-TECH-008/009 DECIDED; formulações anteriores de pendência desses dois IDs são históricas. [Decisão canônica](../../../../decisions/owner-completion-lock-coordination-2026-10-27.md). Permanecem HARDs e demais PENDs/gates da Task, incluindo 004–007 quando aplicáveis; decisão não prova implementação.

## Sprint 12 — reconciliação, 2026-11-04

CANCELLATION-001 e ORDER-ALIGNMENT-002 DONE; PEND-TECH-009 DECIDED. READY para decisão atômica, sem implementação nem Sprint futura atribuída. [Evidência AC/DoD e validações](../../../../../../support/evidence/testing/sprint-12-foundations.md). [Sprint 12](../../../../sprints/sprint-12.md). Anotações anteriores sem implementação são históricas. RELEASE NOT READY; Phase 18 não executada.


## Sprint 13 — execução local, 2026-11-05

Commitment exclusivo da [Sprint 13](../../../../sprints/sprint-13.md), sobre baseline 3f0d874 sem novo commit. Confirmação explícita preserva POST de intenção, revalida estado/ownership/authority sob Order lock e grava CANCELLED + decisão causal + audit atomicamente. Nenhum consumidor financeiro/estoque/notificação ou Completion executado. Quatro AC e cinco itens técnicos de DoD comprovados na [evidência](../../../../../../support/evidence/testing/sprint-13-cancellation-atomicity.md); review separada AGENT-17 ainda pendente. Status remoto não alterado.

## Phase 17 — aceite técnico local, 2026-11-05

DONE após review independente: 4 AC/5 DoD atendidos; 11 hashes e XMLs658/166 conferidos. [Review](../../../../../../support/evidence/testing/phase-17-sprint-13-2026-11-05.md). Sem sincronização remota, commit ou release. Rechecagem de CurrentActor não prova revogação de requisição em andamento; RISK-SEC-002 permanece OPEN.
