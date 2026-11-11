# EPIC-STOCK-COMPENSATION — Causal Stock Compensation and Reinstatement

## Epic ID

`EPIC-STOCK-COMPENSATION`

## Title

Causal Stock Compensation and Reinstatement

## Status

`PARTIALLY IMPLEMENTED / CONFLICTING`

## Priority

`CRITICAL`

## Task Breakdown Readiness

`READY WITH OPEN DEPENDENCIES`

## Objective

Completar no Catalog os movimentos causais e invariantes necessários para cancelamento, reintegração física de Return e fulfillment de Exchange, sem duplicar compensações nem transferir ownership de estoque.

## Why This Epic Exists

Sprint12 introduziu movimentos/restrições causais e bloqueou criação administrativa genérica dos tipos protegidos. Sprint14 implementa localmente o boundary de reversão por Cancellation confirmada; reintegração física, fulfillment Exchange e integração dos consumidores permanecem pendentes. CONF-006 e SEC-WO-001 exigem referências causais, idempotência, autorização e concorrência.

## Current State

`PARTIALLY IMPLEMENTED / CONFLICTING`: ledger/reservas e fundação causal da Sprint12 existem; boundary interno de compensação na Sprint14 deriva a venda original de causa confirmada. Não há integração automática do consumidor Cancellation003 nem consumidores Return/Exchange. Validação/review atuais pertencem à evidência da Sprint14.

## Target State

Cancellation compensa venda online uma única vez; somente item fisicamente devolvido e vendável aumenta estoque via `RETURN`; Exchange consome reserva e registra exatamente um fulfillment; cada movimento tem causa autorizada, integridade transacional e auditabilidade.

## In Scope

- movimentos `ONLINE_SALE_REVERSAL` e `EXCHANGE_FULFILLMENT`;
- reforço causal de `RETURN` e referências a processos autorizados;
- idempotência, locks, constraints, reservas e auditoria;
- boundaries Catalog usados por Cancellation, Return e Exchange;
- compatibilidade do ledger existente.

## Out of Scope

- ownership dos processos Cancellation/Return/Exchange;
- decisão de Refund ou resolução comercial;
- criar módulo Inventory separado;
- edição destrutiva de migrations aplicadas.

## Requirements

- FR-002, FR-005, FR-006 e FR-013;
- NFR-001, NFR-002, NFR-004, NFR-005 e NFR-013.

## Business Rules

- BR-005, BR-006, BR-017, BR-020–BR-022 e BR-027.

## Use Cases

- UC-003, UC-005, UC-006 e UC-010.

## ADRs

- ADR-003;
- ADR-004 para efeitos/eventos;
- ADR-007 para validação de produção.

## Security Requirements

- SEC-WO-001: compensação duplicada é release blocker;
- authorization, causal reference, idempotency e concurrency evidence.

## Pending Decisions

- PEND-TECH-007 — estados/resoluções de Return que autorizam movimentos;
- PEND-TECH-009 — ordem global de locks;
- PEND-TECH-010 — eventos/recovery quando aplicável.

## Conflicts

- CONF-006;
- CONF-002/007 como processos consumidores ausentes.

## Risks

- RISK-FIN-001 e RISK-FIN-004 no impacto financeiro/autoridade;
- RISK-ARCH-001 se o efeito for entregue duas vezes.

## Technical Debt

TD-003 é relevante para inspeção das migrations Catalog. Nenhum TD canônico substitui CONF-006.

## Dependencies

- sem hard dependency para modelar o boundary Catalog;
- EPIC-RETURN define a causa física/resolução;
- EPIC-ORDER-ALIGNMENT define o estado de venda/cancelamento;
- EPIC-MESSAGING-RELIABILITY quando o efeito atravessa commit/module boundary.

## Dependents

- EPIC-CANCELLATION, EPIC-RETURN, EPIC-EXCHANGE e EPIC-COMPLETION;
- EPIC-SECURITY-VALIDATION.

## Release Impact

- Development: foundation paralelizável com consumers;
- Staging: requer migrations e concurrency tests;
- Production/Security/Financial Flow: blocker para fluxos afetados;
- Legal: classificação da Return continua dependente da política validada.

## Validation Expectations

Testes de causa autorizada, duplicate suppression, locks/races, constraints, rollback, reserva/consumo, item não vendável e integração com cada processo; evidência de que replay/restart não duplica estoque.

## Tasks

| Task | Title | Status | Main dependencies | Main blocker |
| --- | --- | --- | --- | --- |
| [TASK-STOCK-COMPENSATION-001](tasks/TASK-STOCK-COMPENSATION-001-introduce-causal-stock-movements.md) | Introduzir movimentos causais de estoque e compatibilidade | DONE | Ver Dependencies na Task canônica. | Ver Blocking Conditions e reavaliação 2026-10-27 na Task canônica. |
| [TASK-STOCK-COMPENSATION-002](tasks/TASK-STOCK-COMPENSATION-002-compensate-cancelled-online-sale.md) | Compensar venda online cancelada exatamente uma vez | DONE | Ver Dependencies na Task canônica. | Ver Blocking Conditions e reavaliação 2026-10-27 na Task canônica. |
| [TASK-STOCK-COMPENSATION-003](tasks/TASK-STOCK-COMPENSATION-003-reintegrate-inspected-return-stock.md) | Reintegrar estoque somente após Return física vendável | BLOCKED | Ver Dependencies na Task canônica. | Ver Blocking Conditions e reavaliação 2026-10-27 na Task canônica. |
| [TASK-STOCK-COMPENSATION-004](tasks/TASK-STOCK-COMPENSATION-004-fulfill-exchange-stock-once.md) | Reservar e cumprir estoque de Exchange uma única vez | BLOCKED | Ver Dependencies na Task canônica. | Ver Blocking Conditions e reavaliação 2026-10-27 na Task canônica. |

+## Completion Outcome

Catalog registra cada compensação, reintegração e fulfillment exatamente uma vez, com causa rastreável e sem expor operações genéricas indevidas aos módulos consumidores.

## Reconciliação administrativa — 2026-10-27

TASK-STOCK-COMPENSATION-001 READY conforme [checkpoint](../../../../../support/assessments/audit/pending-backlog-checkpoint-2026-10-27.md). Linhas históricas em sentido contrário são substituídas apenas para essa Task; não altera critérios do Epic, scope/AC/DoD ou release gates. Nenhuma implementação ou nova Sprint nesta execução.

## Sprint 12 — fundação entregue

Task 001 DONE (1/4 do Epic); Epic permanece parcial. Cancellation002 READY, sem execução; consumidores de estoque e demais efeitos permanecem nas Tasks próprias. [Sprint 12](../../../sprints/sprint-12.md). Nenhum release gate fechado.

## Phase 17 da Sprint 13 — estado local

Cancellation002 DONE; Stock002 READY para futuro planejamento após verificação de HARDs/009/010. Epic permanece parcial; efeitos não antecipados. [Review](../../../../../support/evidence/testing/phase-17-sprint-13-2026-11-05.md). Remoto não verificado; RELEASE NOT READY.

## Phase 17 da Sprint 14 — estado técnico local

Tasks001/002 DONE (2/4); Epic permanece parcial. Compensação interna de Cancellation validada, sem consumidor003/Completion ou Return/Exchange. [Review](../../../../../support/evidence/testing/phase-17-sprint-14-2026-11-06.md). BUG-TEST-001 OPEN, timeout Hikari efêmero explicitado e remoto não verificado; RELEASE NOT READY.
