# EPIC-REFUND — Refund Obligation Ledger, Execution and Reconciliation

## Epic ID

`EPIC-REFUND`

## Title

Refund Obligation Ledger, Execution and Reconciliation

## Status

`PLANNED / NOT IMPLEMENTED / RELEASE BLOCKER`

## Priority

`CRITICAL`

## Task Breakdown Readiness

`READY WITH OPEN DEPENDENCIES`

## Objective

Implementar no Payment um ledger persistente de obrigações de Refund, allocations imutáveis, attempts, execução conservadora, reconciliação e projeções separadas da cobrança original.

## Why This Epic Exists

FR-007/008/012 e ADR-002 decidiram o modelo, mas só existem Payment attempts de cobrança. `PaymentStatus.REFUNDED` legado conflita com a baseline; SEC-WO-001 e RISK-FIN-001–006 permanecem blockers.

## Current State

`NOT IMPLEMENTED`: cobrança atual possui autoridade server-side, attempt, webhook/inbox e reconciliação parcial. Não existem Refund, RefundAttempt, RefundAllocation, committed amount, worker/recovery ou resumo derivado.

## Target State

Uma intenção autorizada cria obrigação durável antes do efeito externo; o valor fica comprometido uma vez; attempts não recomprometem; resultados ambíguos bloqueiam novos movimentos e são reconciliados; allocations são imutáveis; projeções distinguem cobrança e Refund.

## In Scope

- ledger Refund/Attempt/Allocation e invariantes/constraints;
- cálculo autoritativo, ownership e limites reembolsáveis;
- idempotency, claim/lease, retry explícito, webhook/inbox e reconciliation;
- adapter do provider validado e recovery após crash/restart;
- projeções cliente/admin e compatibilidade de `REFUNDED` legado.

## Out of Scope

- Cancellation/Return como owners da intenção de negócio;
- decidir API/produto Mercado Pago sem evidência oficial;
- chargeback como automação de Refund fora da baseline;
- fechar SEC-WO-001 apenas porque a função existe.

## Requirements

- FR-007, FR-008 e FR-012;
- NFR-001–NFR-008 e NFR-013 conforme aplicáveis ao fluxo financeiro.

## Business Rules

- BR-008–BR-012, BR-016, BR-023, BR-025, BR-026 e BR-028.

## Use Cases

- UC-007; integra UC-003, UC-005 e UC-010.

## ADRs

- ADR-002, ADR-004 e ADR-007.

## Security Requirements

- SEC-WO-001 integralmente para Refund;
- backend-authoritative amounts, ownership, IDOR/BOLA, over-refund, concurrency, replay, webhook authenticity, recovery e residual risk.

## Pending Decisions

- PEND-TECH-004–006;
- PEND-TECH-009/010;
- PEND-SEC-001;
- PEND-LEGAL-001/002 e PEND-DATA-001 como external/release dependencies.

## Conflicts

- CONF-004 e CONF-005;
- CONF-011 para transporte/recovery.

## Risks

- RISK-FIN-001–RISK-FIN-006;
- RISK-OPS-001, RISK-DATA-001, RISK-ARCH-001 e RISK-LEGAL-001.

## Technical Debt

- TD-001 pertence diretamente a este Epic e exige estratégia compatível baseada em dados;
- TD-002 aplica-se às novas APIs/projeções;
- TD-003 exige inspeção SQL direta.

## Dependencies

- EPIC-MESSAGING-RELIABILITY — durable work/recovery;
- provider oficial/sandbox — `EXTERNAL DEPENDENCY`;
- EPIC-INFRASTRUCTURE-READINESS e EPIC-OPERATIONS-READINESS — staging/recovery/monitoring;
- EPIC-QUALITY-GATE — reliable evidence.

## Dependents

- EPIC-CANCELLATION e EPIC-RETURN;
- EPIC-COMPLETION;
- EPIC-SECURITY-VALIDATION.

## Release Impact

- Development: pode ser decomposto com Tasks bloqueadas por PENDs específicos;
- Staging: requer provider autorizado ou mocks/sandbox e recovery exercitado;
- Production/Security/Financial Flow: release blocker até SEC-WO-001;
- Legal/External: contrato do provider e validações legais permanecem obrigatórios.

## Validation Expectations

Testes determinísticos de over-refund, concorrência, idempotência, ownership, parameter tampering, webhook falso/duplicado/reordenado, timeout/5xx/empty response, crash/restart, reconciliation, stock/process integration e provider sandbox autorizado; evidência e risco residual.

## Tasks

| Task | Title | Status | Main dependencies | Main blocker |
| --- | --- | --- | --- | --- |
| [TASK-REFUND-001](tasks/TASK-REFUND-001-validate-mercado-pago-refund-contract.md) | Validar contrato oficial Mercado Pago para Refund | READY WITH OPEN DEPENDENCIES | EXTERNAL: access to official current docs/sandbox; owner authorization for any sandbox action. | Research can start; completion blocked if official product/account context unavailable. |
| [TASK-REFUND-002](tasks/TASK-REFUND-002-resolve-refund-model-decisions.md) | Fechar decisões do modelo, transições e recovery de Refund | READY WITH OPEN DEPENDENCIES | HARD input: REFUND-001 for provider-specific choices; DECISION: owner/security review. | Can prepare now; completion waits official provider evidence and decision. |
| [TASK-REFUND-003](tasks/TASK-REFUND-003-persist-refund-ledger.md) | Persistir Refund, attempts e allocations imutáveis | BLOCKED | HARD/DECISION: REFUND-002; provider-independent portions do not require REFUND-001. | Blocked until enum/constraint/idempotency decisions approved. |
| [TASK-REFUND-004](tasks/TASK-REFUND-004-create-authorized-refund-obligation.md) | Criar obrigação de Refund com valor autoritativo | BLOCKED | HARD: REFUND-003; source Cancellation/Return contracts; DECISION: PEND-TECH-006/009. | Blocked until ledger and source cause contracts exist. |
| [TASK-REFUND-005](tasks/TASK-REFUND-005-execute-refund-provider-attempts.md) | Executar Refund attempts idempotentes no provider | BLOCKED | HARD: REFUND-001/002/003; MESSAGING-RELIABILITY-003; INFRA provider config. | Blocked until official contract and claim/retry decisions approved. |
| [TASK-REFUND-006](tasks/TASK-REFUND-006-reconcile-refund-webhooks-and-recovery.md) | Reconciliar webhooks, resultados ambíguos e recovery de Refund | BLOCKED | HARD: REFUND-005; MESSAGING-RELIABILITY-003/004; OPERATIONS-READINESS-002; provider contract. | Blocked until provider webhook/query behavior and recovery decisions approved. |
| [TASK-REFUND-007](tasks/TASK-REFUND-007-align-refund-projections-and-legacy-status.md) | Alinhar projeções de Refund e PaymentStatus.REFUNDED legado | BLOCKED | HARD: REFUND-003/004; decision/model from REFUND-002. | Blocked until ledger semantics exist and real legacy data impact analyzed. |

+## Completion Outcome

Obrigações de Refund são persistentes, reconciliáveis e limitadas por autoridade interna; retries e falhas não perdem nem duplicam movimento financeiro, e a cobrança original permanece semanticamente separada.

## Legal Gate Reconciliation — 2026-09-30

[Owner decision](../../../decisions/owner-legal-engineering-decision-2026-09-30.md): PEND-LEGAL-001 remains PENDING / RELEASE GATE, NON-BLOCKING FOR DEVELOPMENT AND CLIENT HOMOLOGATION; PEND-LEGAL-002 business/product DECIDED, contractual validation PENDING / RELEASE GATE. Baseline and versioned provisional content authorize technical AC/DoD. All other HARD/TECH/SEC/INFRA/DATA/OPS blockers remain; this note does not promote this Task/Epic or authorize commercial operation.
