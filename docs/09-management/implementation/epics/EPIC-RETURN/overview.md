# EPIC-RETURN — Return Request, Inspection and Resolution

## Epic ID

`EPIC-RETURN`

## Title

Return Request, Inspection and Resolution

## Status

`PARTIALLY IMPLEMENTED — fundação e operação administrativa aceitas localmente`

## Priority

`CRITICAL`

## Task Breakdown Readiness

`READY WITH OPEN DEPENDENCIES`

## Objective

Implementar Return como processo persistente separado de Order, Cancellation, Exchange e Refund, cobrindo solicitação, elegibilidade, recebimento, inspeção, resolução, quantidades e acompanhamento.

## Why This Epic Exists

FR-004/005 e UC-004/005 exigem um processo próprio. CONF-007, PEND-TECH-007 e BR-013–019 preservam distinções físicas, jurídicas e financeiras.

## Current State

`PARTIAL`: a Sprint 16 implementou a fundação persistente de Return e ReturnItem, com vínculo a `deliveredAt` e às linhas de Order, compromissos e histórico. A Sprint 17 implementou os fatos administrativos de recebimento, inspeção, resolução e chegada excepcional, aceitos localmente após validação integral e Phase17. Solicitação pública e efeitos permanecem nas Tasks próprias. [Contrato](../../../../03-architecture/return-foundation-contract.md).

## Target State

Cliente proprietário solicita itens/quantidades elegíveis; backend controla ownership e conflitos; owner autorizado recebe/inspeciona/resuelve; quantidade e estados são auditáveis; reintegração, Refund, Exchange e contato são efeitos separados; incerteza segue avaliação operacional.

## In Scope

- aggregate Return/ReturnItem e state machine aprovada;
- elegibilidade, quantidades, ownership e acompanhamento;
- recebimento, inspeção, condição física e resolução estruturada;
- referências causais para Stock, Refund, Exchange, Notification e Completion;
- projeções autorizadas e auditoria.

## Out of Scope

- logística reversa automatizada;
- motor jurídico ou decisão legal automática;
- executar Refund/Exchange/estoque dentro de Return;
- inventar estados/motivos pendentes.

## Requirements

- FR-004, FR-005, FR-008, FR-010 e FR-013;
- NFR-001–NFR-008, NFR-011 e NFR-013 conforme aplicáveis.

## Business Rules

- BR-004, BR-005, BR-013–BR-019, BR-023, BR-026 e BR-027.

## Use Cases

- UC-004, UC-005, UC-008 e UC-010.

## ADRs

- ADR-001–ADR-004 e ADR-007.

## Security Requirements

- SEC-WO-001 quando Return produz Refund;
- ownership, IDOR/BOLA, mass assignment, authorization, quantity races, stock/refund authority e audit.

## Pending Decisions

- PEND-TECH-007 DECIDED para o contrato documental MVP, conforme Return001;
- PEND-TECH-004–006 quando produz Refund;
- PEND-TECH-008–010;
- PEND-LEGAL-001 e PEND-DATA-001 como external/release dependencies.

## Conflicts

- CONF-006 e CONF-007;
- CONF-005 para Refund/Completion dependentes.

## Risks

- RISK-FIN-001, RISK-FIN-004, RISK-OPS-001, RISK-ARCH-001 e RISK-LEGAL-001.

## Technical Debt

TD-002 aplica-se aos futuros contratos HTTP; TD-003 exige inspeção SQL direta.

## Dependencies

- EPIC-ORDER-ALIGNMENT — `HARD DEPENDENCY` para `DELIVERED`/`deliveredAt`;
- EPIC-REFUND e EPIC-STOCK-COMPENSATION — outcome dependencies;
- EPIC-MESSAGING-RELIABILITY e EPIC-NOTIFICATION;
- validação legal é `EXTERNAL / RELEASE DEPENDENCY`.

## Dependents

- EPIC-EXCHANGE;
- EPIC-COMPLETION;
- EPIC-SECURITY-VALIDATION.

## Release Impact

- Development: decomposição possível com estados pendentes marcados;
- Staging: requer integração e dados sintéticos;
- Production/Security/Financial Flow: Refund-capable path depende de SEC-WO-001;
- Legal/External: consumer policy blocks real use.

## Validation Expectations

Testes de ownership, quantidade concorrente, duplicidade, deliveredAt incerto, transições/atores, mass assignment, recebimento/inspeção, item vendável/não vendável, cause creation, audit, restart e isolamento de falha de Notification.

## Tasks

| Task | Title | Status | Main dependencies | Main blocker |
| --- | --- | --- | --- | --- |
| [TASK-RETURN-001](tasks/TASK-RETURN-001-resolve-return-state-contract.md) | Resolver contrato de estados, atores e inspeção de Return | DONE | Ver Dependencies na Task canônica. | Revisão documental MVP de 2026-11-09. |
| [TASK-RETURN-002](tasks/TASK-RETURN-002-persist-return-items-and-quantities.md) | Persistir Return, itens e quantidades comprometidas | DONE | Ver Dependencies na Task canônica. | Aceite técnico local da [Sprint 16](../../../sprints/sprint-16.md). |
| [TASK-RETURN-003](tasks/TASK-RETURN-003-expose-customer-return-request.md) | Expor solicitação e acompanhamento de Return | BLOCKED | Ver Dependencies na Task canônica. | Verificação focal de cutoff e fuso pendente. |
| [TASK-RETURN-004](tasks/TASK-RETURN-004-process-receipt-inspection-resolution.md) | Processar recebimento, inspeção e resolução autorizados | DONE | Ver Dependencies na Task canônica. | Entrada para operação OWNER com permissões específicas. |
| [TASK-RETURN-005](tasks/TASK-RETURN-005-originate-return-resolution-outcomes.md) | Originar resultados causais de Return | BLOCKED | Ver Dependencies na Task canônica. | Ver Blocking Conditions e reavaliação 2026-10-27 na Task canônica. |

+## Completion Outcome

Return mantém verdade própria, física e auditável; nenhuma solicitação implica automaticamente autorização, recebimento, estoque, Exchange ou Refund.

## Legal Gate Reconciliation — 2026-09-30

[Owner decision](../../../decisions/owner-legal-engineering-decision-2026-09-30.md): PEND-LEGAL-001 remains PENDING / RELEASE GATE, NON-BLOCKING FOR DEVELOPMENT AND CLIENT HOMOLOGATION; PEND-LEGAL-002 business/product DECIDED, contractual validation PENDING / RELEASE GATE. Baseline and versioned provisional content authorize technical AC/DoD. All other HARD/TECH/SEC/INFRA/DATA/OPS blockers remain; this note does not promote this Task/Epic or authorize commercial operation.
