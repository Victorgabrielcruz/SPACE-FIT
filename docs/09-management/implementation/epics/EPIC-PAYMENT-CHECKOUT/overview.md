# EPIC-PAYMENT-CHECKOUT — Checkout de Order com Mercado Pago real

## Epic ID

`EPIC-PAYMENT-CHECKOUT`

## Status / Priority

`PARTIALLY IMPLEMENTED / RELEASE BLOCKED` — `CRITICAL`.

## Objective

Habilitar e comprovar o checkout original de Order pelo Mercado Pago real, conforme a decisão do owner de 2026-09-24, usando a integração Orders API já presente e sem tratar `FAKE` como satisfação do MVP.

## Boundary and current state

Payment é dono da seleção do provider, das tentativas, do worker, da consulta e reconciliação da cobrança original. Order cria o checkout e consome o resultado. A `TASK-PAYMENT-CHECKOUT-001` implementou o registro condicional de `MercadoPagoCheckoutAvailability`: com ativação explícita e pré-requisitos locais completos, novos Payments de Order selecionam `MERCADO_PAGO`; o padrão permanece desligado. Há clientes cartão/Pix, webhook/inbox e testes locais, mas nenhuma evidência de checkout real ponta a ponta em staging. CounterSale permanece fora da decisão.

Este Epic cobre o comportamento da cobrança original. `EPIC-ORDER-ALIGNMENT` continua dono do lifecycle e da compatibilidade de `delivery_fee`; `EPIC-REFUND` continua dono da obrigação e execução de Refund. `EPIC-INFRASTRUCTURE-READINESS` fornece secrets, provider, webhook, filas e staging; `EPIC-OPERATIONS-READINESS` fornece alertas, incidentes e rollback; `EPIC-SECURITY-VALIDATION` verifica as fronteiras de segurança. Uma Task deste Epic não fecha esses gates transversais.

## In scope

- ativação controlada da seleção `MERCADO_PAGO` para novos Payments de Order, preservando a distinção de CounterSale e a reconciliação das tentativas existentes;
- validação específica de cartão, Pix, webhook, worker, fila/DLQ e consulta autoritativa em sandbox/staging autorizado;
- evidência da jornada SPACE-FIT, do checkout até Order paga ou resultado terminal correto, com ownership, idempotência e reversão segura.

## Out of scope

- criar credenciais, provisionar staging ou operar secrets (`INFRASTRUCTURE-READINESS-002/004/005`);
- implementar Refund ou decidir `PEND-TECH-005`, que trata da API de Refund;
- substituir controles de webhook, mensageria, observabilidade, backup/restore, legal ou security release gates;
- deploy produtivo, cobrança real ou seleção de provider para CounterSale.

## Traceability

- **Decision:** [checkout Mercado Pago do MVP](../../../decisions/phase-18-mercado-pago-checkout.md).
- **Requirement / rule / use case:** FR-001 e BR-001 no ponto de pagamento aprovado para Order; NFR-001/003/005/006/007/010/013; UC-001. A decisão do owner é a fonte direta do requisito de provider real, sem criar FR novo por inferência.
- **Architecture:** ADR-002/004/007; `PaymentInfrastructureConfiguration.paymentProviderResolver`, `MercadoPagoCheckoutAvailability`, `PaymentApplicationService`, `OrderCheckoutApplicationService`, worker/reconciliação de Payment e storefront.
- **Evidence:** [Phase 18](../../../../../support/evidence/release/phase-18-mercado-pago-checkout-2026-09-24.md), [integração](../../../../07-infrastructure/integrations/mercado-pago-checkout.md) e [runbook](../../../../08-operations/payment-rollout.md).

## Dependencies and blockers

`TASK-PAYMENT-CHECKOUT-001` foi implementada e testada localmente sem decisão de Refund; seu resultado está persistido e não valida staging. Para integração em staging, `TASK-PAYMENT-CHECKOUT-002` ainda depende de `INFRASTRUCTURE-READINESS-004/005` e ambiente/conta sandbox autorizados. `TASK-PAYMENT-CHECKOUT-003` depende de `002` para a jornada ponta a ponta. O gate produtivo depende ainda de `QUALITY-GATE-004`, observabilidade/rollback, validações de segurança aplicáveis, requisitos MVP e gates legais. `PEND-INFRA-001` bloqueia staging; `PEND-OPS-001/002`, `PEND-DATA-001` e `PEND-LEGAL-001/002` permanecem nos gates correspondentes. `PEND-TECH-005` e `PEND-SEC-001` não são predecessores da implementação da cobrança original; continuam bloqueando Refund e os fluxos cobertos por `SEC-WO-001`.

Não há aresta de `INFRASTRUCTURE-READINESS-005` para as Tasks deste Epic: o smoke genérico de ambiente antecede a validação funcional do provider. A reversão técnica de novos Payments não pode abandonar a reconciliação de tentativas Mercado Pago anteriores.

## Risks and security

Riscos pertinentes ao checkout original: exposição de secrets/instruções, fraude por webhook, replays, cobrança duplicada, divergência de referência/valor/moeda, perda de mensagens e ausência de alertas. A aplicação de `RISK-FIN-001–006` a Refund permanece no escopo canônico de `SEC-WO-001`; a validação desta cobrança não é evidência substituta para Refund. Não registrar PAN/CVV, Access Token, segredo de webhook, QR ou payload bruto em Git, logs ou evidência.

## Completion criteria

As três Tasks têm aceite e evidência próprios; a integração real é observada em staging autorizado do checkout SPACE-FIT com cartão e Pix de teste, reconciliação e rollback seguro. A conclusão deste Epic não altera automaticamente `RELEASE NOT READY`.

## Tasks

| Task | Status | Outcome |
|---|---|---|
| [TASK-PAYMENT-CHECKOUT-001](tasks/TASK-PAYMENT-CHECKOUT-001-enable-real-order-provider.md) | DONE | Seleção segura do provider real para novos Payments de Order, com testes locais. |
| [TASK-PAYMENT-CHECKOUT-002](tasks/TASK-PAYMENT-CHECKOUT-002-validate-provider-in-staging.md) | BLOCKED | Integração cartão/Pix, webhook, worker e consulta validada em staging/sandbox. |
| [TASK-PAYMENT-CHECKOUT-003](tasks/TASK-PAYMENT-CHECKOUT-003-prove-spacefit-checkout-journey.md) | BLOCKED | Jornada ponta a ponta e evidência versionada do checkout original. |

## Legal Gate Reconciliation — 2026-09-30

[Owner decision](../../../decisions/owner-legal-engineering-decision-2026-09-30.md): PEND-LEGAL-001 remains PENDING / RELEASE GATE, NON-BLOCKING FOR DEVELOPMENT AND CLIENT HOMOLOGATION; PEND-LEGAL-002 business/product DECIDED, contractual validation PENDING / RELEASE GATE. Baseline and versioned provisional content authorize technical AC/DoD. All other HARD/TECH/SEC/INFRA/DATA/OPS blockers remain; this note does not promote this Task/Epic or authorize commercial operation.
