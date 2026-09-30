# EPIC-ORDER-ALIGNMENT — Canonical Order Fulfillment and Delivery Alignment

## Epic ID

`EPIC-ORDER-ALIGNMENT`

## Title

Canonical Order Fulfillment and Delivery Alignment

## Status

`DONE — ENGINEERING BASELINE`, Sprint 9, 2026-09-30; release gates preservados.

## Priority

`CRITICAL`

## Task Breakdown Readiness

`READY FOR TASK BREAKDOWN`

## Objective

Alinhar checkout e Order ao ciclo canônico `IN_PREPARATION → SHIPPED → DELIVERED` e ao aceite versionado de entrega externa, preservando dados e consumidores existentes durante a evolução.

## Why This Epic Exists

Contexto histórico da abertura: checkout/consulta/cobrança terminavam em `PENDING_PAYMENT → PAID/CANCELLED` e calculavam/cobravam `delivery_fee`, divergindo de FR-001/003 e ADR-001/005. Tasks 001–005 alinharam essa baseline sem apagar dados históricos.

## Current State

`CONFIRMED / DONE no escopo de engenharia`: 001–005 concluídas. Lifecycle canônico, transições autorizadas/locking/audit, taxa externa excluída dos novos Orders/Payments, aceite provisório versionado imutável e consumidores/contratos compatíveis. Sprint 9 comprova checkout DELIVERY→Payment aprovado→preparação→envio→entrega, total/aceite histórico, ownership e unicidade de publicação no Registry. `delivery_fee`/PAID históricos conservados com adapters explícitos. Dashboard admin é demonstrativo; Notification/Reporting e processos pós-venda continuam em Epics próprios. [Evidência](../../../../../support/evidence/testing/task-order-alignment-005-2026-09-30.md).

## Target State

Pagamento aprovado coloca Order em `IN_PREPARATION`; owner autorizado conduz envio/entrega; cliente proprietário acompanha estados/timestamps; `SHIPPED` e `CANCELLED` são mutuamente exclusivos; entrega externa é aceita de forma versionada e nenhum custo externo compõe Order, Payment ou Refund.

## In Scope

- modelo/transições/API/projeções do fulfillment canônico;
- ownership e autorização das transições;
- alinhamento compatível de `delivery_fee`, total, Payment e frontend;
- versão/`acceptedAt` da política de entrega;
- eventos/integrações de Order necessários à baseline.

## Out of Scope

- Cancellation, Return, Exchange e Refund como processos;
- logística, cálculo de frete ou acordo externo automatizado;
- definir política jurídica de entrega;
- editar migration já aplicada sem estratégia compatível.

## Requirements

- FR-001 e FR-003;
- NFR-001, NFR-002, NFR-004, NFR-005, NFR-008, NFR-011 e NFR-013.

## Business Rules

- BR-001, BR-003, BR-004, BR-024 e BR-032.

## Use Cases

- UC-001 e UC-002.

## ADRs

- ADR-001 e ADR-005;
- ADR-004 para eventos;
- ADR-007 para release readiness.

## Security Requirements

Ownership, autorização server-side, integridade das transições e autoridade financeira; SEC-WO-001 aplica-se às integrações com os processos pós-venda, não é fechado aqui.

## Pending Decisions

- PEND-LEGAL-001/002 são `EXTERNAL / RELEASE DEPENDENCIES`;
- nenhum PEND atual bloqueia a decomposição técnica inicial, mas compatibilidade deve ser analisada com dados reais.

## Conflicts

- CONF-001 e CONF-003;
- CONF-002 como dependent de Cancellation.

## Risks

- RISK-LEGAL-001;
- RISK-FIN-004 quanto a autoridade financeira/ownership na integração futura.

## Technical Debt

- TD-002 deve ser considerado em contratos HTTP alterados;
- TD-003 exige confirmar diretamente as migrations Order/Payment.

## Dependencies

- EPIC-MESSAGING-RELIABILITY para alocação final de eventos críticos;
- EPIC-QUALITY-GATE para regression evidence;
- validação legal como dependency de release, não de implementação inicial.

## Dependents

- EPIC-CANCELLATION — depende de `IN_PREPARATION`/`SHIPPED`;
- EPIC-RETURN — depende de `DELIVERED`/`deliveredAt` e ownership;
- EPIC-COMPLETION e EPIC-SECURITY-VALIDATION.

## Release Impact

- Development: foundation do pós-venda;
- Staging: exige migração/API/frontend integrados;
- Production/Financial Flow: baseline deste Epic validada em ambiente isolado; isso não fecha SEC-WO-001, staging/integração real ou gates globais;
- Legal/External Gate: mecanismo de aceite implementado; conteúdo definitivo e contrato precisam de validação externa, sem bloquear engenharia/homologação.

## Validation Expectations

Testes de transição, ownership, concorrência cancel×ship, compatibilidade de dados/API/frontend, cálculo autoritativo sem custo externo, eventos idempotentes e evidência de migração segura em ambiente autorizado.

## Tasks

| Task | Title | Status | Main dependencies | Main blocker |
| --- | --- | --- | --- | --- |
| [TASK-ORDER-ALIGNMENT-001](tasks/TASK-ORDER-ALIGNMENT-001-evolve-canonical-order-lifecycle.md) | Evoluir o lifecycle persistente canônico de Order | DONE | SOFT: Payment approved event; QUALITY-GATE. | Migration, compatibilidade e testes comprovados; envio/entrega continuam em 002. |
| [TASK-ORDER-ALIGNMENT-002](tasks/TASK-ORDER-ALIGNMENT-002-implement-authorized-fulfillment-transitions.md) | Implementar transições autorizadas de envio e entrega | DONE | HARD/ARCH predecessores DONE. | Sprint 7: backend autorizado, audit imutável, locking/Registry e 623 testes integrais verdes; futuros consumers/Cancellation fora do escopo. |
| [TASK-ORDER-ALIGNMENT-003](tasks/TASK-ORDER-ALIGNMENT-003-remove-delivery-fee-financial-authority.md) | Remover delivery_fee da autoridade financeira com compatibilidade | DONE | SOFT: ORDER-ALIGNMENT-001; EXTERNAL RELEASE: PEND-LEGAL-001/002. | Cálculo/Payment dos novos Orders alinhados; aceite 004 DONE, validação jurídica definitiva somente release. |
| [TASK-ORDER-ALIGNMENT-004](tasks/TASK-ORDER-ALIGNMENT-004-record-versioned-delivery-acceptance.md) | Registrar aceite versionado da entrega externa | DONE | SOFT 003 DONE; jurídico somente release. | Owner autoriza implementação integral/texto provisório; nenhum blocker técnico. |
| [TASK-ORDER-ALIGNMENT-005](tasks/TASK-ORDER-ALIGNMENT-005-align-order-consumers-and-regression.md) | Alinhar consumidores e validar regressão integrada de Order | DONE | HARD: ORDER-ALIGNMENT-001..004; ARCH: MESSAGING-RELIABILITY-001, todos DONE. | Sprint 9: 633 backend / 17 frontend PASS, consumidores/contratos e adapters verificados. |

## Completion Outcome

Order representa o ciclo aprovado e a entrega externa sem incorporar custo; Cancellation e Return recebem estados/timestamps autoritativos para seus próprios processos.

## Legal Gate Reconciliation — 2026-09-30

[Owner decision](../../../decisions/owner-legal-engineering-decision-2026-09-30.md): PEND-LEGAL-001 remains PENDING / RELEASE GATE, NON-BLOCKING FOR DEVELOPMENT AND CLIENT HOMOLOGATION; PEND-LEGAL-002 business/product DECIDED, contractual validation PENDING / RELEASE GATE. Baseline and versioned provisional content authorize technical AC/DoD. All other HARD/TECH/SEC/INFRA/DATA/OPS blockers remain; this note does not promote this Task/Epic or authorize commercial operation.
