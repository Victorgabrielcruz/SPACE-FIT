# TASK-PAYMENT-CHECKOUT-003 — Comprovar jornada ponta a ponta do checkout SPACE-FIT

## Status / Priority / Severity

`BLOCKED` — `CRITICAL` / release blocker do checkout do MVP. Sem Sprint atribuída.

## Epic / Source

`EPIC-PAYMENT-CHECKOUT`. Decisão do owner, [Phase 18](../../../../release-readiness.md), [runbook Payment](../../../../../08-operations/payment-rollout.md) e lacuna de evidência da integração original.

## Objective

Preservar prova versionada de que a aplicação SPACE-FIT, e não apenas um cliente isolado da Orders API, conclui o checkout real de Order em staging autorizado.

## Scope

Jornadas storefront → `POST /api/v1/checkout` → PaymentAttempt `202` → worker/provider → webhook/lookup → GET da Order, com cartão e Pix de teste; novos Orders chegam a `IN_PREPARATION` somente após confirmação reconciliada (`PAID` permanece estado histórico); isolamento de customer, reenvio de `clientRequestId`, falha/retomada e reversão de novas seleções sem abandonar tentativas antigas. Registrar eventuais divergências de fulfillment/`delivery_fee` como blockers de `EPIC-ORDER-ALIGNMENT`, sem mudá-las aqui.

## Out of scope

Refund, pós-venda, configuração de secrets/staging, deploy produtivo, cobrança real, aprovação legal ou fechamento de security work orders.

## Dependencies / blockers / PENDs

- **HARD:** `TASK-PAYMENT-CHECKOUT-002`; staging/conta de teste já validados. O escopo de Order usado na jornada deve estar estável e documentado; correções de lifecycle pertencem a `EPIC-ORDER-ALIGNMENT`.
- **RELEASE:** `TASK-QUALITY-GATE-004`, `TASK-OPERATIONS-READINESS-005`, validação de segurança e requisitos MVP são gates separados, não predecessores circulares desta prova.
- **PEND:** `PEND-INFRA-001` impede o ambiente; `PEND-OPS-001` afeta monitoramento/rollback produtivo; `PEND-LEGAL-001/002` continuam gates de compras reais. Nenhum PEND de Refund é resolvido.
- **Blocker atual:** integração de staging não validada; a admissão local do provider real existe em `PAYMENT-CHECKOUT-001`, mas não há ativação/validação em staging nem prova E2E.

## Affected components

Storefront Payment/Order pages, Order checkout/query, Payment attempt/worker/reconciliação, webhook e infraestrutura de teste. Não ampliar responsabilidades de Order/Payment.

## Security / data / API

Somente conta e dados sintéticos autorizados; teste de ownership e ausência de exposição de dados financeiros; nenhuma credencial, PAN/CVV, QR ou payload bruto no relatório. Preservar valor server-side, idempotência e estados conservadores de tentativa ambígua.

## Risks

Falso positivo por smoke isolado da Orders API, `202` interpretado como aprovação, Order de outro customer exposta, divergência de total/`delivery_fee` ou rollback que abandone tentativas antigas. `RISK-LEGAL-001` e gates de Order/Operations permanecem fora do aceite desta Task.

## Acceptance criteria

- [ ] Jornada cartão e jornada Pix de teste mostram seleção `MERCADO_PAGO` e evolução de Order/Payment/Attempt baseada em resultado reconciliado; `202` não é registrado como pagamento aprovado.
- [ ] Mesmo `clientRequestId` e redelivery não criam segunda cobrança; outro customer não obtém Order ou instrução Pix.
- [ ] Falhas e reversão de novos Payments são exercitadas sem perder consulta/recovery de tentativas anteriores.
- [ ] Evidência correlaciona build/SHA, configuração não sensível, ambiente, passos, IDs sanitizados, resultados, limites e riscos residuais; smoke isolado do provider não satisfaz o aceite.

## Definition of Done

Jornadas e testes executados em staging autorizado, resultados revisados, evidência versionada, gaps encaminhados às Tasks proprietárias, docs/Graphify atualizados se houver código. A Task não declara release READY nem fecha Refund/webhook/security/legal/operations automaticamente.

## Traceability / expected evidence

FR-001; BR-001; UC-001; NFR-001/002/003/005/006/010/013; ADR-002/004/007; decisão Mercado Pago de 2026-09-24. Evidência esperada: relatório E2E de cartão/Pix do SPACE-FIT, logs sanitizados e estados correlacionados de Order/Payment/Attempt, resultado de ownership/idempotência/reversão e SHA. Nenhuma execução ocorreu nesta reentrada.

## Legal Gate Reconciliation — 2026-09-30

[Owner decision](../../../../decisions/owner-legal-engineering-decision-2026-09-30.md): PEND-LEGAL-001 remains PENDING / RELEASE GATE, NON-BLOCKING FOR DEVELOPMENT AND CLIENT HOMOLOGATION; PEND-LEGAL-002 business/product DECIDED, contractual validation PENDING / RELEASE GATE. Baseline and versioned provisional content authorize technical AC/DoD. All other HARD/TECH/SEC/INFRA/DATA/OPS blockers remain; this note does not promote this Task/Epic or authorize commercial operation.
