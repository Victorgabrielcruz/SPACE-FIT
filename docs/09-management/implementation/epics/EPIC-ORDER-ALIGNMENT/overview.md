# EPIC-ORDER-ALIGNMENT — Canonical Order Fulfillment and Delivery Alignment

## Epic ID

`EPIC-ORDER-ALIGNMENT`

## Title

Canonical Order Fulfillment and Delivery Alignment

## Status

`PARTIALLY IMPLEMENTED / CONFLICTING`

## Priority

`CRITICAL`

## Task Breakdown Readiness

`READY FOR TASK BREAKDOWN`

## Objective

Alinhar checkout e Order ao ciclo canônico `IN_PREPARATION → SHIPPED → DELIVERED` e ao aceite versionado de entrega externa, preservando dados e consumidores existentes durante a evolução.

## Why This Epic Exists

O sistema implementa checkout, consulta e cobrança, mas termina no modelo atual `PENDING_PAYMENT → PAID/CANCELLED`; calcula/persiste/cobra `delivery_fee`. Isso conflita com FR-001/003 e ADR-001/005 e bloqueia Cancellation/Return corretos.

## Current State

`PARTIALLY IMPLEMENTED / CONFLICTING`: Order, items, checkout, Payment e ownership de consulta existem e têm testes. A Task 001 persistiu o lifecycle e a 003 retirou a entrega da autoridade financeira de novos Orders. A 002 implementou comandos autorizados de shipment/delivery, locking, audit, fatos internos e consulta própria de timestamps. O schema/API preservam `delivery_fee` histórico. Aceite versionado e interface/consumidores finais permanecem em 004/005; Epic não concluído.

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
- Production/Financial Flow: comportamento atual não atende baseline;
- Legal/External Gate: aceite e política precisam de validação externa.

## Validation Expectations

Testes de transição, ownership, concorrência cancel×ship, compatibilidade de dados/API/frontend, cálculo autoritativo sem custo externo, eventos idempotentes e evidência de migração segura em ambiente autorizado.

## Tasks

| Task | Title | Status | Main dependencies | Main blocker |
| --- | --- | --- | --- | --- |
| [TASK-ORDER-ALIGNMENT-001](tasks/TASK-ORDER-ALIGNMENT-001-evolve-canonical-order-lifecycle.md) | Evoluir o lifecycle persistente canônico de Order | DONE | SOFT: Payment approved event; QUALITY-GATE. | Migration, compatibilidade e testes comprovados; envio/entrega continuam em 002. |
| [TASK-ORDER-ALIGNMENT-002](tasks/TASK-ORDER-ALIGNMENT-002-implement-authorized-fulfillment-transitions.md) | Implementar transições autorizadas de envio e entrega | DONE | HARD/ARCH predecessores DONE. | Sprint 7: backend autorizado, audit imutável, locking/Registry e 623 testes integrais verdes; futuros consumers/Cancellation fora do escopo. |
| [TASK-ORDER-ALIGNMENT-003](tasks/TASK-ORDER-ALIGNMENT-003-remove-delivery-fee-financial-authority.md) | Remover delivery_fee da autoridade financeira com compatibilidade | DONE | SOFT: ORDER-ALIGNMENT-001; EXTERNAL RELEASE: PEND-LEGAL-001/002. | Cálculo/Payment dos novos Orders alinhados; aceite e validação legal ainda pendentes. |
| [TASK-ORDER-ALIGNMENT-004](tasks/TASK-ORDER-ALIGNMENT-004-record-versioned-delivery-acceptance.md) | Registrar aceite versionado da entrega externa | DONE | SOFT 003 DONE; jurídico somente release. | Owner autoriza implementação integral/texto provisório; nenhum blocker técnico. |
| [TASK-ORDER-ALIGNMENT-005](tasks/TASK-ORDER-ALIGNMENT-005-align-order-consumers-and-regression.md) | Alinhar consumidores e validar regressão integrada de Order | READY | HARD: ORDER-ALIGNMENT-001..004; ARCH: MESSAGING-RELIABILITY-001. | 001–004 e matriz arquitetural DONE; nenhum blocker técnico restante. |

## Completion Outcome

Order representa o ciclo aprovado e a entrega externa sem incorporar custo; Cancellation e Return recebem estados/timestamps autoritativos para seus próprios processos.

## Legal Gate Reconciliation — 2026-09-30

[Owner decision](../../../decisions/owner-legal-engineering-decision-2026-09-30.md): PEND-LEGAL-001 remains PENDING / RELEASE GATE, NON-BLOCKING FOR DEVELOPMENT AND CLIENT HOMOLOGATION; PEND-LEGAL-002 business/product DECIDED, contractual validation PENDING / RELEASE GATE. Baseline and versioned provisional content authorize technical AC/DoD. All other HARD/TECH/SEC/INFRA/DATA/OPS blockers remain; this note does not promote this Task/Epic or authorize commercial operation.
