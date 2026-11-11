# EPIC-CANCELLATION — Durable Pre-Shipment Cancellation

## Epic ID

`EPIC-CANCELLATION`

## Title

Durable Pre-Shipment Cancellation

## Status

`PARTIALLY IMPLEMENTED — foundations and local decision; effects/completion pending`

## Priority

`CRITICAL`

## Task Breakdown Readiness

`READY WITH OPEN DEPENDENCIES`

## Objective

Permitir ao cliente proprietário cancelar integralmente um Order em `IN_PREPARATION`, com decisão atômica contra envio e coordenação durável de Refund, compensação de estoque, notificação e conclusão.

## Why This Epic Exists

FR-002/013 e UC-003 estão decididos. Processo/API/persistência e decisão local foram entregues nas Sprints 12–13; efeitos e Completion permanecem pendentes. CONF-002/005/006 e SEC-WO-001 registram as lacunas e o release blocker.

## Current State

`PARTIAL`: intenção e decisão local persistidas, com exclusão cancel×ship, ownership, audit e retry/rollback. Rejeição de pagamento é causa distinta. Refund, compensação, Notification e Completion continuam nas Tasks próprias; FR-002 integral e release permanecem pendentes.

## Target State

Cliente autenticado cancela o pedido inteiro somente em `IN_PREPARATION`; a transação decide de forma mutuamente exclusiva contra `SHIPPED`; processo persistente conduz efeitos idempotentes; falhas/retries não duplicam; Completion ocorre apenas quando obrigações estão estáveis.

## In Scope

- aggregate/processo Cancellation e ownership;
- comando/API e transição atômica cancel×ship;
- criação das intenções/causas para Refund, estoque e Notification;
- estado durável, retry/recovery, auditoria e projeções;
- integração com Completion.

## Out of Scope

- cancelar item individual no MVP;
- Cancellation após `SHIPPED`;
- executar Refund ou estoque dentro do módulo Order;
- logística/Return/Exchange.

## Requirements

- FR-002 e FR-013;
- NFR-001–NFR-007 e NFR-013 conforme UC-003.

## Business Rules

- BR-002–BR-007 e BR-027.

## Use Cases

- UC-003 e UC-010.

## ADRs

- ADR-001–ADR-004 e ADR-007.

## Security Requirements

- SEC-WO-001: ownership, IDOR/BOLA, autoridade financeira, replay, races, effects duplication e Completion.

## Pending Decisions

- PEND-TECH-004–006 para Refund;
- PEND-TECH-008/009 para completion/locks;
- PEND-TECH-010 para delivery boundary;
- PEND-SEC-001 blocks release, não planejamento;
- PEND-LEGAL-001 como external/release dependency.

## Conflicts

- CONF-002, CONF-005 e CONF-006.

## Risks

- RISK-FIN-001–RISK-FIN-005, RISK-ARCH-001 e RISK-LEGAL-001 conforme integrações.

## Technical Debt

TD-003 exige inspeção de migrations. TD-001 pertence ao Refund, não deve ser resolvido dentro de Order.

## Dependencies

- EPIC-ORDER-ALIGNMENT — `HARD DEPENDENCY`;
- EPIC-REFUND e EPIC-STOCK-COMPENSATION — `HARD COMPLETION DEPENDENCIES`;
- EPIC-MESSAGING-RELIABILITY e EPIC-NOTIFICATION — durable/outcome dependencies;
- EPIC-COMPLETION fecha o processo sem ser absorvido por este Epic.

## Dependents

- EPIC-COMPLETION;
- EPIC-SECURITY-VALIDATION;
- financial flow release gate.

## Release Impact

- Development: workstream planejável com integrações explícitas;
- Staging: precisa de flows integrados e concurrency tests;
- Production/Security/Financial Flow: bloqueado por SEC-WO-001;
- Legal/External: política de consumidor deve ser validada.

## Validation Expectations

Ownership/IDOR, estado permitido, cancel×ship, cancel×cancel, retry/replay, rollback, duplicate message, Refund/stock cause uniqueness, notification failure isolation, crash/restart e Completion não prematura.

## Tasks

| Task | Title | Status | Main dependencies | Main blocker |
| --- | --- | --- | --- | --- |
| [TASK-CANCELLATION-001](tasks/TASK-CANCELLATION-001-persist-cancellation-process.md) | Persistir processo e contrato de Cancellation | DONE | Ver Dependencies na Task canônica. | Ver Blocking Conditions e reavaliação 2026-10-27 na Task canônica. |
| [TASK-CANCELLATION-002](tasks/TASK-CANCELLATION-002-enforce-atomic-cancel-ship-decision.md) | Garantir decisão atômica cancel × ship | DONE | Ver Dependencies na Task canônica. | Ver Blocking Conditions e reavaliação 2026-10-27 na Task canônica. |
| [TASK-CANCELLATION-003](tasks/TASK-CANCELLATION-003-originate-post-cancellation-effects.md) | Originar efeitos causais de Cancellation | BLOCKED | Ver Dependencies na Task canônica. | Ver Blocking Conditions e reavaliação 2026-10-27 na Task canônica. |
| [TASK-CANCELLATION-004](tasks/TASK-CANCELLATION-004-reconcile-cancellation-completion.md) | Reconciliar e concluir Cancellation | BLOCKED | Ver Dependencies na Task canônica. | Ver Blocking Conditions e reavaliação 2026-10-27 na Task canônica. |

+## Completion Outcome

Cancellation é processo próprio, durável e auditável; decide corretamente contra envio e origina efeitos distintos sem executá-los duas vezes ou ocultar pendências.

## Legal Gate Reconciliation — 2026-09-30

[Owner decision](../../../decisions/owner-legal-engineering-decision-2026-09-30.md): PEND-LEGAL-001 remains PENDING / RELEASE GATE, NON-BLOCKING FOR DEVELOPMENT AND CLIENT HOMOLOGATION; PEND-LEGAL-002 business/product DECIDED, contractual validation PENDING / RELEASE GATE. Baseline and versioned provisional content authorize technical AC/DoD. All other HARD/TECH/SEC/INFRA/DATA/OPS blockers remain; this note does not promote this Task/Epic or authorize commercial operation.

## Reconciliação administrativa — 2026-10-27

TASK-CANCELLATION-001 READY conforme [checkpoint](../../../../../support/assessments/audit/pending-backlog-checkpoint-2026-10-27.md). Linhas históricas em sentido contrário são substituídas apenas para essa Task; não altera critérios do Epic, scope/AC/DoD ou release gates. Nenhuma implementação ou nova Sprint nesta execução.

## Sprint 12 — fundação entregue

Task 001 DONE (1/4 do Epic); Epic permanece parcial. Cancellation002 READY, sem execução; consumidores de estoque e demais efeitos permanecem nas Tasks próprias. [Sprint 12](../../../sprints/sprint-12.md). Nenhum release gate fechado.

## Phase 17 da Sprint 13 — estado local

Cancellation002 DONE; Stock002 READY para futuro planejamento após verificação de HARDs/009/010. Epic permanece parcial; efeitos não antecipados. [Review](../../../../../support/evidence/testing/phase-17-sprint-13-2026-11-05.md). Remoto não verificado; RELEASE NOT READY.
