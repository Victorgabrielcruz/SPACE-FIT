# EPIC-EXCHANGE — Processo de troca

## Epic ID

`EPIC-EXCHANGE`

## Title

Processo de troca

## Status

NOT IMPLEMENTED

## Priority

HIGH

## Task Breakdown Readiness

READY WITH OPEN DEPENDENCIES

## Objective

Implementar a capacidade de troca como processo próprio, iniciado a partir de uma devolução elegível, com autorização, reserva de estoque, fulfillment único e efeitos idempotentes.

## Why This Epic Exists

`FR-006`, `BR-020`–`BR-022`, `UC-006` e `ADR-003` definem a troca, mas a Phase 11 confirmou que ela não existe em código, API, dados ou testes. `CONF-007` registra a ausência e `CONF-006` registra a lacuna dos tipos causais de estoque.

## Current State

**NOT IMPLEMENTED.** O sistema possui Catalog e estoque, mas não possui processo persistente de Exchange, reserva vinculada à troca, autorização administrativa específica nem evidência de fulfillment único.

## Target State

Exchange deve existir como processo separado de Return e Refund, condicionado à elegibilidade e inspeção aplicáveis, com reserva/baixa de estoque causal, transições autorizadas, idempotência, auditabilidade e comunicação dos resultados.

## In Scope

- processo e estados persistentes de Exchange;
- vínculo causal com Return e itens elegíveis;
- autorização e ownership aplicáveis;
- reserva, confirmação e compensação de estoque sob responsabilidade de Catalog;
- prevenção de fulfillment duplicado;
- eventos e notificações necessários;
- concorrência, idempotência, auditoria e evidência de validação.

## Out of Scope

- redefinir a política jurídica de troca;
- executar Refund como parte implícita da troca;
- implementar o processo de Return, o ledger de Refund ou o provedor de notificação dentro deste Epic;
- escolher parâmetros ainda pendentes ou organizar Sprints.

## Requirements

- FR: `FR-006`
- NFR: `NFR-001`, `NFR-002`, `NFR-003`, `NFR-004`, `NFR-005`, `NFR-007`, `NFR-011`, `NFR-013`

## Business Rules

`BR-020`, `BR-021`, `BR-022` e as regras de estoque/autoridade relacionadas.

## Use Cases

`UC-006`.

## ADRs

`ADR-003`, `ADR-004` e, para implantação/operabilidade, `ADR-007`.

## Security Requirements

Autorização server-side, integridade da reserva, idempotência, concorrência, prevenção de replay/duplicação, auditabilidade e validação antes de release. Os controles da capacidade não são substituídos por `EPIC-SECURITY-VALIDATION`.

## Pending Decisions

- `PEND-TECH-007`: bloqueia detalhes de estados, atores, motivos e inspeção herdados de Return.
- `PEND-TECH-009`: bloqueia detalhes de lock ordering e validação concorrente.
- `PEND-TECH-010`: bloqueia a alocação final de eventos/outbox/DLQ.
- `PEND-LEGAL-001`: dependência externa/de release para a política aplicável.
- `PEND-LEGAL-002`: dependência externa/de release para responsabilidades logísticas.

## Conflicts

`CONF-006` e `CONF-007`.

## Risks

`RISK-ARCH-001`, `RISK-OPS-001`, `RISK-LEGAL-001` e riscos de autorização, concorrência e integridade de estoque cobertos pelos NFRs.

## Technical Debt

`TD-002` pode afetar a consistência do contrato de erros. `TD-003` permanece limitação transversal da análise de migrations e exige confirmação direta do SQL.

## Dependencies

- **HARD:** `EPIC-RETURN` fornece a origem e a elegibilidade do processo.
- **HARD:** `EPIC-STOCK-COMPENSATION` fornece movimentos causais e reserva/compensação consistentes.
- **RELEASE:** `EPIC-MESSAGING-RELIABILITY`, `EPIC-NOTIFICATION`, `EPIC-SECURITY-VALIDATION` e validações jurídicas externas.

## Dependents

`EPIC-COMPLETION` quando a troca fizer parte do encerramento verificável de um processo pós-venda.

## Release Impact

- Development: habilita a capacidade aprovada.
- Staging: exige integrações e cenários concorrentes no ambiente isolado.
- Production: bloqueado até controles, infraestrutura, operação e validações externas aplicáveis.
- Security: autorização, idempotência e concorrência são gates.
- Financial Flow: deve preservar a separação entre Exchange e Refund.
- Legal/External Gate: política e responsabilidade logística exigem validação externa.

## Validation Expectations

Evidência de estados e transições, ownership/autorização, reserva concorrente, fulfillment único, idempotência, compensação, eventos/notificações e execução em ambiente representativo.

## Tasks

| Task | Title | Status | Main dependencies | Main blocker |
| --- | --- | --- | --- | --- |
| [TASK-EXCHANGE-001](tasks/TASK-EXCHANGE-001-persist-authorized-exchange.md) | Persistir Exchange autorizado a partir de Return | BLOCKED | HARD: RETURN-004/005; DECISION: PEND-TECH-007; EXTERNAL RELEASE: PEND-LEGAL-001/002. | Blocked até elegibilidade/resolução de Return estarem decididas e implementadas. |
| [TASK-EXCHANGE-002](tasks/TASK-EXCHANGE-002-reserve-replacement-stock.md) | Reservar estoque de reposição concorrentemente | BLOCKED | HARD: EXCHANGE-001 e STOCK-COMPENSATION-001; DECISION: PEND-TECH-009/010. | Blocked até processo Exchange e mecanismo causal/concorrente aprovados. |
| [TASK-EXCHANGE-003](tasks/TASK-EXCHANGE-003-fulfill-exchange-exactly-once.md) | Cumprir Exchange exatamente uma vez | BLOCKED | HARD: EXCHANGE-002 e STOCK-COMPENSATION-004; ARCH: MESSAGING-RELIABILITY-003. | Blocked até reserva e movimentos causais. |
| [TASK-EXCHANGE-004](tasks/TASK-EXCHANGE-004-publish-exchange-outcomes.md) | Publicar e reconciliar resultados de Exchange | BLOCKED | HARD: EXCHANGE-003, NOTIFICATION-002, MESSAGING-RELIABILITY-003/004; CONDITIONAL: COMPLETION-0… | Blocked até contracts e publication boundary. |

+## Completion Outcome

Uma troca elegível pode ser criada, autorizada, reservada, cumprida ou compensada exatamente uma vez, com histórico verificável e sem confundir o processo com Return ou Refund.

## Legal Gate Reconciliation — 2026-09-30

[Owner decision](../../../decisions/owner-legal-engineering-decision-2026-09-30.md): PEND-LEGAL-001 remains PENDING / RELEASE GATE, NON-BLOCKING FOR DEVELOPMENT AND CLIENT HOMOLOGATION; PEND-LEGAL-002 business/product DECIDED, contractual validation PENDING / RELEASE GATE. Baseline and versioned provisional content authorize technical AC/DoD. All other HARD/TECH/SEC/INFRA/DATA/OPS blockers remain; this note does not promote this Task/Epic or authorize commercial operation.
