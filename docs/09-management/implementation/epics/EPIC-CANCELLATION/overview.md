# EPIC-CANCELLATION — Durable Pre-Shipment Cancellation

## Epic ID

`EPIC-CANCELLATION`

## Title

Durable Pre-Shipment Cancellation

## Status

`PLANNED / NOT IMPLEMENTED`

## Priority

`CRITICAL`

## Task Breakdown Readiness

`READY WITH OPEN DEPENDENCIES`

## Objective

Permitir ao cliente proprietário cancelar integralmente um Order em `IN_PREPARATION`, com decisão atômica contra envio e coordenação durável de Refund, compensação de estoque, notificação e conclusão.

## Why This Epic Exists

FR-002/013 e UC-003 estão decididos, mas não existe CancellationProcess, API, persistence ou completion. CONF-002/005/006 e SEC-WO-001 registram as lacunas e o release blocker.

## Current State

`NOT IMPLEMENTED`: Order atual tem `CANCELLED` ligado ao modelo de checkout/pagamento pendente, não o processo canônico pós-pagamento. Não há lock cancel×ship, obrigação de Refund, movimento causal ou orquestração durável.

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
| [TASK-CANCELLATION-001](tasks/TASK-CANCELLATION-001-persist-cancellation-process.md) | Persistir processo e contrato de Cancellation | READY WITH OPEN DEPENDENCIES | HARD EPIC: EPIC-ORDER-ALIGNMENT. DECISION: PEND-TECH-008/009 afetam conclusão e lock, mas o mo… | Conclusão permanece bloqueada até contrato de estado e integração com ORDER-ALIGNMENT estarem … |
| [TASK-CANCELLATION-002](tasks/TASK-CANCELLATION-002-enforce-atomic-cancel-ship-decision.md) | Garantir decisão atômica cancel × ship | BLOCKED | HARD: CANCELLATION-001 e ORDER-ALIGNMENT-002. DECISION: PEND-TECH-009. | BLOCKED até decisão de lock ordering/controle concorrente e lifecycle canônico do Order. |
| [TASK-CANCELLATION-003](tasks/TASK-CANCELLATION-003-originate-post-cancellation-effects.md) | Originar efeitos causais de Cancellation | BLOCKED | HARD: CANCELLATION-002, REFUND-004, STOCK-COMPENSATION-002, NOTIFICATION-001; ARCHITECTURAL: M… | Blocked até contratos consumidores e boundary de entrega PEND-TECH-010 estarem definidos. |
| [TASK-CANCELLATION-004](tasks/TASK-CANCELLATION-004-reconcile-cancellation-completion.md) | Reconciliar e concluir Cancellation | BLOCKED | HARD: CANCELLATION-003, COMPLETION-001/002 e efeitos consumidores; RELEASE: OPERATIONS-READINE… | Blocked por PEND-TECH-008 e conclusão verificável dos efeitos. |

+## Completion Outcome

Cancellation é processo próprio, durável e auditável; decide corretamente contra envio e origina efeitos distintos sem executá-los duas vezes ou ocultar pendências.

## Legal Gate Reconciliation — 2026-09-30

[Owner decision](../../../decisions/owner-legal-engineering-decision-2026-09-30.md): PEND-LEGAL-001 remains PENDING / RELEASE GATE, NON-BLOCKING FOR DEVELOPMENT AND CLIENT HOMOLOGATION; PEND-LEGAL-002 business/product DECIDED, contractual validation PENDING / RELEASE GATE. Baseline and versioned provisional content authorize technical AC/DoD. All other HARD/TECH/SEC/INFRA/DATA/OPS blockers remain; this note does not promote this Task/Epic or authorize commercial operation.

## Reconciliação administrativa — 2026-10-27

TASK-CANCELLATION-001 READY conforme [checkpoint](../../../../../support/assessments/audit/pending-backlog-checkpoint-2026-10-27.md). Linhas históricas em sentido contrário são substituídas apenas para essa Task; não altera critérios do Epic, scope/AC/DoD ou release gates. Nenhuma implementação ou nova Sprint nesta execução.
