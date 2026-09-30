# EPIC-MESSAGING-RELIABILITY — Durable Messaging Boundaries and Recovery

## Epic ID

`EPIC-MESSAGING-RELIABILITY`

## Title

Durable Messaging Boundaries and Recovery

## Status

`PARTIALLY IMPLEMENTED / CONFLICTING`

## Priority

`CRITICAL`

## Task Breakdown Readiness

`MESSAGING-RELIABILITY-001/002` DONE; implementação do Epic ainda depende das demais Tasks

## Objective

Aplicar a fronteira decidida entre eventos internos Spring Modulith e transporte externo outbox/SNS/SQS, com recuperação, idempotência e operação explícitas para cada publicação crítica.

## Why This Epic Exists

Primitivas de Modulith, `event_publication`, outbox, processed messages, SNS/SQS e DLQs existem. O owner aprovou a alocação por publicação em `PEND-TECH-010`; a Sprint 6 migrou os três novos efeitos Identity↔Customer ao Registry com compatibilidade legada. Catalog→Reporting ainda usa outbox para destino interno e a limpeza de links Catalog→Storefront ainda não usa Registry. `CONF-011`/`RISK-ARCH-001` permanecem abertos. Os antigos erros de bootstrap de `event_publication` foram corrigidos por `QUALITY-GATE-002`; não são blocker atual deste Epic.

## Current State

`PARTIALLY IMPLEMENTED / CONFLICTING`: transporte e alguns controles existem; a [matriz decidida](../../../../03-architecture/event-publication-decisions.md) identifica os desvios, mas recovery/ordering variam e infraestrutura não está comprovadamente provisionada.

## Target State

Cada publicação tem owner, semântica, mecanismo único, idempotency/deduplication, retry/DLQ/recovery, payload mínimo e observabilidade conhecidos; redelivery/restart não perde nem duplica efeitos críticos.

## In Scope

- matriz de publicação e classificação INTERNAL/EXTERNAL;
- fronteiras Modulith/outbox/inbox e correção do drift atual;
- retry, DLQ, duplicate suppression, ordering quando exigido e recovery;
- contratos/eventos dos novos fluxos em colaboração com seus Epics;
- evidência de contextos e entrega local/AWS autorizada.

## Out of Scope

- regras de negócio internas de Cancellation/Return/Refund/Notification;
- provisionar toda a infraestrutura AWS;
- transformar todo evento em transporte externo;
- criar Reporting sem requirement/boundary aprovado.

## Requirements

- NFR-001, NFR-003, NFR-004, NFR-007 e NFR-013;
- suporta FR-002, FR-007, FR-009, FR-011 e FR-013.

## Business Rules

- BR-007, BR-010–BR-012 e BR-027 conforme os efeitos assíncronos afetados.

## Use Cases

- UC-003, UC-007–UC-010.

## ADRs

- ADR-004;
- ADR-002 e ADR-007 para obrigações financeiras e recovery.

## Security Requirements

- SEC-WO-001 para replay, duplicate handling, webhook/recovery e crash/restart;
- SEC-IDENT-001 quando a entrega de recovery utilizar transporte durável.

## Decisions and Pending Decisions

- PEND-TECH-010 — DECIDED em 2026-09-29 na [matriz canônica](../../../../03-architecture/event-publication-decisions.md); implementação e validação continuam pendentes;
- PEND-OPS-001 — bloqueia thresholds finais, não a arquitetura base.

## Conflicts

- CONF-011.

## Risks

- RISK-ARCH-001;
- RISK-OPS-001;
- RISK-FIN-002 e RISK-FIN-005 nos fluxos financeiros.

## Technical Debt

TD-003 limita relações SQL do grafo para outbox/inbox/event registry; migrations devem ser verificadas diretamente. Nenhum outro TD é exclusivo deste Epic.

## Dependencies

- EPIC-QUALITY-GATE — contexts confiáveis;
- EPIC-INFRASTRUCTURE-READINESS — `RELEASE DEPENDENCY` para recursos AWS reais;
- EPIC-OPERATIONS-READINESS — alertas/recovery operacionais.

## Dependents

- EPIC-NOTIFICATION, EPIC-REFUND, EPIC-CANCELLATION, EPIC-RETURN, EPIC-EXCHANGE e EPIC-COMPLETION;
- EPIC-SECURITY-VALIDATION.

## Release Impact

- Development: reduz drift e torna efeitos testáveis;
- Staging/Production: exige transporte configurado/provisionado e recovery exercitado;
- Security/Financial Flow: evita perda/duplicação e sustenta SEC-WO-001;
- Identity Exposure: aplica-se se recovery usar transporte externo.

## Validation Expectations

Testes de um mecanismo por publicação, redelivery, duplicate suppression, restart/crash, DLQ, recovery, payload mínimo, ordering aplicável e observabilidade; evidência local e, quando autorizado, no transporte provisionado.

## Tasks

| Task | Title | Status | Main dependencies | Main blocker |
| --- | --- | --- | --- | --- |
| [TASK-MESSAGING-RELIABILITY-001](tasks/TASK-MESSAGING-RELIABILITY-001-define-publication-delivery-matrix.md) | Definir matriz canônica de publicação e entrega | DONE | PEND-TECH-010 DECIDED; capability Epics fornecem eventos futuros. | Matriz revisada com [evidência própria](../../../../../support/evidence/architecture/task-messaging-reliability-001-2026-09-29.md); não migra runtime. |
| [TASK-MESSAGING-RELIABILITY-002](tasks/TASK-MESSAGING-RELIABILITY-002-realign-identity-customer-event.md) | Realinhar Identity→Customer ao mecanismo interno aprovado | DONE | HARD: TASK-MESSAGING-RELIABILITY-001 e QUALITY-GATE-002 DONE. | Registry, compatibilidade in-flight e provas PostgreSQL na [evidência](../../../../../support/evidence/messaging/task-messaging-reliability-002-2026-09-29.md). |
| [TASK-MESSAGING-RELIABILITY-003](tasks/TASK-MESSAGING-RELIABILITY-003-standardize-durable-message-processing.md) | Padronizar claim, lease, inbox e recovery duráveis | BLOCKED | HARD: MESSAGING-RELIABILITY-001 DONE; DECISION: PEND-TECH-006 para Refund-specific semantics. | Matriz concluída; lease/claim de Refund ainda pendentes no escopo canônico. |
| [TASK-MESSAGING-RELIABILITY-004](tasks/TASK-MESSAGING-RELIABILITY-004-implement-dlq-recovery-observability.md) | Implementar DLQ, recovery e observabilidade por publicação | BLOCKED | HARD: MESSAGING-RELIABILITY-001/003; INFRASTRUCTURE-READINESS; OPERATIONS-READINESS. | Bloqueada para validation real até staging/provisioning e PEND-OPS-001; implementação versiona… |
| [TASK-MESSAGING-RELIABILITY-005](tasks/TASK-MESSAGING-RELIABILITY-005-validate-messaging-reliability.md) | Validar redelivery, restart e fronteiras de mensageria | BLOCKED | HARD: MESSAGING-RELIABILITY-002/003/004; QUALITY-GATE-004; capability publications. | Bloqueada até mechanisms/handlers existirem; staging evidence depende PEND-INFRA-001. |

+## Completion Outcome

Publicações críticas atravessam uma fronteira única e comprovada, e falhas de transporte ficam recuperáveis e observáveis sem duplicar efeitos de negócio.
