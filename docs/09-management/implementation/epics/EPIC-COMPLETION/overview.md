# EPIC-COMPLETION — Selos verificáveis de conclusão

## Epic ID

`EPIC-COMPLETION`

## Title

Selos verificáveis de conclusão dos processos pós-venda

## Status

NOT IMPLEMENTED

## Priority

CRITICAL

## Task Breakdown Readiness

READY WITH OPEN DEPENDENCIES

## Objective

Implementar Completion como garantia persistente de que Cancellation e Return só sejam concluídos após todos os efeitos obrigatórios terem sido satisfeitos uma única vez.

## Why This Epic Exists

`FR-013`, `BR-027`, `UC-003`/`UC-010` e `ADR-001`/`ADR-003`/`ADR-007` exigem conclusão verificável. A Phase 11 confirmou ausência de selos, checklist, constraints, locks e testes, classificando a lacuna como blocker de release pós-venda.

## Current State

**NOT IMPLEMENTED.** Não há modelo de Completion nem prova persistente de que Refund, compensação de estoque, notificação e demais efeitos obrigatórios foram concluídos antes do encerramento do processo.

## Target State

Processos pós-venda devem alcançar conclusão somente por uma transição server-side protegida, baseada no checklist canônico aprovado, com integridade transacional, idempotência, auditoria e possibilidade de reconciliação.

## In Scope

- conceito persistente de Completion e sua causalidade;
- checklist de efeitos obrigatórios por processo;
- constraints, locks e transações necessários;
- prevenção de conclusão prematura ou duplicada;
- reconciliação e auditabilidade da conclusão;
- evidência de falha segura e concorrência.

## Out of Scope

- implementar os efeitos de Cancellation, Return, Refund, estoque ou Notification;
- decidir silenciosamente o checklist ainda pendente;
- declarar Completion como substituto de reconciliação operacional;
- criar Tasks ou Sprints.

## Requirements

- FR: `FR-002`, `FR-004`, `FR-005`, `FR-008`, `FR-013`
- NFR: `NFR-001`, `NFR-002`, `NFR-003`, `NFR-004`, `NFR-006`, `NFR-007`, `NFR-013`

## Business Rules

`BR-027` e as regras dos efeitos causais referenciados pelos processos de Cancellation e Return.

## Use Cases

`UC-003` e `UC-010`; `UC-004`, `UC-005` e `UC-007` fornecem resultados relacionados quando o processo aplicável exige Return/Refund.

## ADRs

`ADR-001`, `ADR-003`, `ADR-004` e `ADR-007`.

## Security Requirements

`SEC-WO-001` permanece aberto. Completion deve preservar autoridade server-side, integridade histórica, idempotência, concorrência, prevenção de efeitos duplicados, reconciliação e trilha auditável.

## Pending Decisions

- `PEND-TECH-008`: DECIDED; checklist documental em COMPLETION-001, implementação ainda não comprovada.
- `PEND-TECH-009`: DECIDED; ordem global canônica, provas concorrentes nas Tasks de implementação.
- `PEND-TECH-010`: afeta confirmação durável de efeitos assíncronos.
- `PEND-SEC-001`: bloqueia o release dos fluxos financeiros afetados.

## Conflicts

`CONF-002`, `CONF-005`, `CONF-006` e `CONF-007` formam o contexto dos efeitos ainda ausentes; nenhum deles é encerrado por este planejamento.

## Risks

`RISK-FIN-001`, `RISK-FIN-002`, `RISK-FIN-003`, `RISK-FIN-006`, `RISK-OPS-001` e `RISK-ARCH-001`.

## Technical Debt

`TD-001` afeta a semântica financeira usada pelo checklist. `TD-003` exige validação direta das migrations.

## Dependencies

- **HARD:** `EPIC-CANCELLATION`, `EPIC-RETURN`, `EPIC-REFUND`, `EPIC-STOCK-COMPENSATION` e `EPIC-NOTIFICATION` devem expor resultados causais verificáveis.
- **RELEASE:** `EPIC-MESSAGING-RELIABILITY`, `EPIC-OPERATIONS-READINESS` e `EPIC-SECURITY-VALIDATION`.

## Dependents

Os gates de release dos fluxos de Cancellation e Return dependem deste Epic; nenhum outro Epic funcional deve ser artificialmente bloqueado quando Completion não fizer parte de seu fluxo.

## Release Impact

- Development: integra os efeitos dos workstreams pós-venda.
- Staging: requer cenários de falha, retry e concorrência em ambiente representativo.
- Production: blocker para fechamento confiável dos processos afetados.
- Security/Financial Flow: componente do `SEC-WO-001` e do gate financeiro.

## Validation Expectations

Evidência de que conclusões prematuras e duplicadas são rejeitadas, todos os efeitos exigidos são verificáveis, falhas/retries são reconciliáveis e transações concorrentes preservam invariantes.

## Tasks

| Task | Title | Status | Main dependencies | Main blocker |
| --- | --- | --- | --- | --- |
| [TASK-COMPLETION-001](tasks/TASK-COMPLETION-001-resolve-completion-checklists.md) | Resolver checklists canônicos de Completion | DONE | PEND-TECH-008/009 DECIDED; fontes aprovadas. | Sprint 10: checklist documental; runtime 002/003 ainda BLOCKED. |
| [TASK-COMPLETION-002](tasks/TASK-COMPLETION-002-persist-causal-completion-view.md) | Persistir visão causal de Completion | BLOCKED | HARD/DECISION: COMPLETION-001; HARD: outcomes de Cancellation/Return/Refund/Stock/Notification… | Blocked até checklist e contracts causais. |
| [TASK-COMPLETION-003](tasks/TASK-COMPLETION-003-enforce-idempotent-completion.md) | Aplicar conclusão idempotente e reconciliável | BLOCKED | HARD: COMPLETION-002 e todos os checklist effects; DECISION: PEND-TECH-009; RELEASE: OPERATION… | Blocked até causal view, lock decision e effects implementados. |

+## Completion Outcome

Cancellation e Return só podem ser marcados como concluídos quando o checklist aprovado estiver integralmente satisfeito e registrado de forma idempotente, concorrente e auditável.

## Sprint 10 — consolidação documental

[Checklist canônico](../../../../03-architecture/completion-checklists.md) concluído em COMPLETION-001. Epic continua NOT IMPLEMENTED para runtime: 1/3 Tasks Done, 002/003 Blocked. Não equivale à implementação de selos ou fechamento de riscos/segurança.
