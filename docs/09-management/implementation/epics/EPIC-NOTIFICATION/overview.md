# EPIC-NOTIFICATION — Durable Notifications and Authorized Operational Contact

## Epic ID

`EPIC-NOTIFICATION`

## Title

Durable Notifications and Authorized Operational Contact

## Status

`PLANNED / NOT IMPLEMENTED FOR NEW FLOWS`

## Priority

`HIGH`

## Task Breakdown Readiness

`READY WITH OPEN DEPENDENCIES`

## Objective

Disponibilizar comunicação durável, mínima e observável para resultados de pós-venda e recuperação de senha, além de contato operacional autorizado, sem tornar Notification fonte de verdade do negócio.

## Why This Epic Exists

FR-009/010 e UC-008 exigem notificações e contato; FR-011 depende de entrega de código. A Phase 11 não encontrou módulo/consumer/tabela implementados para esses fluxos. PEND-TECH-003/010 mantêm provider e boundary pendentes.

## Current State

`NOT IMPLEMENTED FOR TARGET FLOWS`: há draft histórico e primitives de messaging, mas não há capacidade canônica implementada para Cancellation/Return/Refund/recovery, resultado durável ou provider validado.

## Target State

Eventos autorizados solicitam comunicação idempotente com payload mínimo; tentativa/resultado de entrega é observável e recuperável; falha não reverte estado válido; contatos são expostos somente a atores autorizados; conteúdo sensível e PII permanecem protegidos.

## In Scope

- boundary da capacidade Notification e contratos mínimos com produtores;
- entrega de e-mail de recovery e comunicações pós-venda decididas;
- idempotência, retry/recovery, observabilidade e auditoria sanitizada;
- projeção/contato operacional com ownership/minimização;
- integração com provider escolhido em ambiente autorizado.

## Out of Scope

- escolher provider antes de PEND-TECH-003;
- alterar estados de negócio por falha de entrega;
- Reporting autônomo ou dashboard completo;
- logística/conversa externa como autoridade sobre Return/Order.

## Requirements

- FR-009, FR-010 e dependency de FR-011;
- NFR-001, NFR-003–NFR-005, NFR-007, NFR-008 e NFR-013.

## Business Rules

- BR-007;
- BR-029–BR-031 para recovery e conteúdo sensível.

## Use Cases

- UC-008 e UC-009.

## ADRs

- ADR-004, ADR-006 e ADR-007.

## Security Requirements

- SEC-IDENT-001 para entrega/enumeração do recovery;
- SEC-WO-001 para outcomes exigidos nos fluxos financeiros;
- minimização, redaction e abuso serão validados por EPIC-SECURITY-VALIDATION.

## Decisions and Pending Decisions

- PEND-TECH-003 — provider/canal e política durável;
- PEND-TECH-010 — DECIDED: Notification interno via Registry; envio a provedor externo é publicação separada/outbox. Implementação depende das Tasks Messaging;
- PEND-OPS-001 — sinais e thresholds finais;
- PEND-DATA-001 — retenção/privacidade como release dependency.

## Conflicts

- CONF-010 para neutralidade/efeitos de recovery;
- CONF-011 para boundary de mensageria.

## Risks

- RISK-OPS-001, RISK-SEC-001, RISK-SEC-008 e RISK-ARCH-001.

## Technical Debt

TD-002 aplica-se a qualquer API/projeção HTTP. TD-003 exige inspeção direta de futuras migrations.

## Dependencies

- EPIC-MESSAGING-RELIABILITY — `HARD ARCHITECTURAL DEPENDENCY`;
- EPIC-INFRASTRUCTURE-READINESS — provider/secrets/deploy;
- EPIC-OPERATIONS-READINESS — métricas/alertas/runbook.

## Dependents

- EPIC-PASSWORD-RECOVERY;
- EPIC-CANCELLATION, EPIC-RETURN e EPIC-COMPLETION para outcomes exigidos;
- EPIC-SECURITY-VALIDATION.

## Release Impact

- Development: contratos e mocks podem avançar com provider pendente;
- Staging: exige conta/sandbox/secrets;
- Production/Security: requer proteção de conteúdo, abuse monitoring e evidence;
- Financial Flow/Identity Exposure: dependency dos fluxos afetados.

## Validation Expectations

Evidência de idempotência, duplicate delivery, retry/recovery, provider failure, payload mínimo, não enumeração por efeito lateral, ownership do contato, redaction e observabilidade em ambiente autorizado.

## Tasks

| Task | Title | Status | Main dependencies | Main blocker |
| --- | --- | --- | --- | --- |
| [TASK-NOTIFICATION-001](tasks/TASK-NOTIFICATION-001-establish-notification-boundary.md) | Estabelecer boundary e contratos canônicos de Notification | READY WITH OPEN DEPENDENCIES | MESSAGING-RELIABILITY-001 ainda não DONE; PEND-TECH-010 DECIDED; provider PEND-TECH-003 PENDING. | Boundary interno decidido; contrato final permanece condicionado. |
| [TASK-NOTIFICATION-002](tasks/TASK-NOTIFICATION-002-process-post-sale-notifications.md) | Processar notificações pós-venda de forma idempotente | BLOCKED | HARD: NOTIFICATION-001, MESSAGING-RELIABILITY-001/003 and source capability events. | Blocked until event contracts/source outcomes exist. |
| [TASK-NOTIFICATION-003](tasks/TASK-NOTIFICATION-003-integrate-recovery-email-provider.md) | Integrar entrega de e-mail de recovery | BLOCKED | HARD: NOTIFICATION-001, PASSWORD-RECOVERY-006, INFRASTRUCTURE-READINESS-004; DECISION: PEND-TE… | Blocked until provider/channel/durable policy approved; fake contract can be prepared. |
| [TASK-NOTIFICATION-004](tasks/TASK-NOTIFICATION-004-expose-authorized-operational-contact.md) | Expor contato operacional autorizado | BLOCKED | HARD: RETURN-002/003 and NOTIFICATION-001; DECISION/RELEASE: PEND-TECH-007, DATA, LEGAL. | Blocked until Return actor/context fields defined; privacy/legal blocks release. |
| [TASK-NOTIFICATION-005](tasks/TASK-NOTIFICATION-005-validate-notification-reliability.md) | Validar idempotência, falhas e observabilidade de Notification | BLOCKED | HARD: NOTIFICATION-002/003/004; MESSAGING-RELIABILITY-005; QUALITY-GATE-004. | Blocked until implementations exist and authorized target available. |

+## Completion Outcome

Fluxos autorizados solicitam e acompanham comunicações duráveis sem transferir a verdade do negócio para o canal externo.
