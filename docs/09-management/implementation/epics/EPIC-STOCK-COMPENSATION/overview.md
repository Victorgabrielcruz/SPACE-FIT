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

Catalog/estoque atual existe, mas `ONLINE_SALE_REVERSAL` e `EXCHANGE_FULFILLMENT` não existem; `RETURN` genérico pode ser criado administrativamente. CONF-006 e SEC-WO-001 exigem referências causais, idempotência, autorização e concorrência.

## Current State

`PARTIALLY IMPLEMENTED / CONFLICTING`: ledger de movimentos, reservas, locks e `RETURN` atual existem. Os novos movimentos e suas restrições causais, integrações e testes não existem.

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
| [TASK-STOCK-COMPENSATION-001](tasks/TASK-STOCK-COMPENSATION-001-introduce-causal-stock-movements.md) | Introduzir movimentos causais de estoque e compatibilidade | READY WITH OPEN DEPENDENCIES | DECISION: PEND-TECH-007 for Return resolution details; PEND-TECH-009 for cross-aggregate lock … | Known types can be modeled; final RETURN authorization waits PEND-TECH-007. |
| [TASK-STOCK-COMPENSATION-002](tasks/TASK-STOCK-COMPENSATION-002-compensate-cancelled-online-sale.md) | Compensar venda online cancelada exatamente uma vez | BLOCKED | HARD: STOCK-COMPENSATION-001, ORDER-ALIGNMENT-001/002, CANCELLATION-002; DECISION: PEND-TECH-0… | Blocked until cancellation cause/state contract exists; final lock/event semantics pending. |
| [TASK-STOCK-COMPENSATION-003](tasks/TASK-STOCK-COMPENSATION-003-reintegrate-inspected-return-stock.md) | Reintegrar estoque somente após Return física vendável | BLOCKED | HARD: STOCK-COMPENSATION-001 and RETURN-004/005; DECISION: PEND-TECH-007/009. | Blocked until inspection/resolution and actor semantics approved. |
| [TASK-STOCK-COMPENSATION-004](tasks/TASK-STOCK-COMPENSATION-004-fulfill-exchange-stock-once.md) | Reservar e cumprir estoque de Exchange uma única vez | BLOCKED | HARD: STOCK-COMPENSATION-001 and EXCHANGE-001/002; DECISION: PEND-TECH-007/009. | Blocked until Exchange eligibility/state and lock order relevant parts defined. |

+## Completion Outcome

Catalog registra cada compensação, reintegração e fulfillment exatamente uma vez, com causa rastreável e sem expor operações genéricas indevidas aos módulos consumidores.

## Reconciliação administrativa — 2026-10-27

TASK-STOCK-COMPENSATION-001 READY conforme [checkpoint](../../../../../support/assessments/audit/pending-backlog-checkpoint-2026-10-27.md). Linhas históricas em sentido contrário são substituídas apenas para essa Task; não altera critérios do Epic, scope/AC/DoD ou release gates. Nenhuma implementação ou nova Sprint nesta execução.
