# TASK-PAYMENT-CHECKOUT-001 — Habilitar provider real para novos Payments de Order

## Status / Priority / Severity

`DONE` — `CRITICAL` / Sprint 2, Phase 16 (2026-09-27). O checkout do MVP permanece release blocked.

## Epic / Source

`EPIC-PAYMENT-CHECKOUT`. Decisão [Mercado Pago real](../../../../decisions/phase-18-mercado-pago-checkout.md), gap de [Phase 18](../../../../release-readiness.md), [runbook Payment](../../../../../08-operations/payment-rollout.md) e evidência focal da Phase 18.

## Objective

Fazer a seleção de `MERCADO_PAGO` funcionar para novos Payments de checkout de Order quando as condições de disponibilidade e configuração forem satisfeitas, sem ativação produtiva implícita, perda de reconciliação ou mudança em CounterSale.

## Scope

- implementar e registrar a disponibilidade de checkout real no runtime com condição explícita, auditável e segura para a implantação autorizada;
- preservar fail closed para configuração ausente/inválida e impedir que `FAKE` seja tomado como evidência de atendimento do MVP;
- assegurar que desativar **novos** Payments Mercado Pago não interrompa webhook, worker, consulta e reconciliação dos Payments já criados;
- cobrir a seleção e reversão com testes locais de configuração, application service e integração simulada.

## Out of scope

Configurar ou inspecionar valores de credenciais, provisionar ambiente, executar cobranças, alterar CounterSale, implementar Refund ou validar provider real em staging.

## Dependencies / blockers / PENDs

- **HARD:** nenhum predecessor de implementação; a interface `MercadoPagoCheckoutAvailability` e a integração parcial já existem.
- **RELEASE:** `TASK-INFRASTRUCTURE-READINESS-004/005`, `TASK-QUALITY-GATE-004`, validação funcional `TASK-PAYMENT-CHECKOUT-002/003`, monitoramento e reversão operacional. Não criar dependência inversa dessas Tasks para `001`.
- **PEND:** `PEND-INFRA-001` limita validação em staging, mas não o código/teste local; `PEND-TECH-005` é de Refund e não bloqueia esta Task.
- **Blocker para DONE:** se a disponibilidade não puder ser limitada a uma implantação autorizada sem ativar produção ou impedir a reconciliação antiga, registrar decisão técnica pendente e não declarar DONE.

## Affected components

`payment/infrastructure/config/PaymentInfrastructureConfiguration`, `MercadoPagoCheckoutAvailability`, `payment/application/PaymentApplicationService`, seleção do provider para Order, `MercadoPagoConfigurationTest`, testes de Payment/Order e configuração não sensível. Order continua dono do checkout; Payment continua dono do provider.

## Security / data / API

Sem credenciais, PAN/CVV, token efêmero, QR ou payload do provider em documentação/logs/testes. Preservar idempotência, referência/valor/moeda autoritativos, isolamento de CounterSale e fluxo de reconciliação. Não há nova API ou migration prevista; registrar qualquer necessidade descoberta antes de ampliar escopo.

## Risks

Ativação acidental em produção, seleção de provider divergente entre instâncias e perda de recovery na reversão. `RISK-OPS-001` e `RISK-ARCH-001` informam observabilidade/mensageria; riscos financeiros de Refund continuam em `SEC-WO-001`, sem serem fechados por esta Task.

## Acceptance criteria

- [x] Com configuração incompleta/inválida ou disponibilidade desabilitada, nenhum Payment novo de Order usa Mercado Pago indevidamente; erro de configuração não expõe valores.
- [x] Com condições completas em implantação local controlada, novos Payments de Order selecionam `MERCADO_PAGO`; CounterSale permanece conforme contrato atual.
- [x] A reversão impede novas seleções sem parar o processamento/recovery de tentativas Mercado Pago já persistidas.
- [x] Testes reproduzíveis exercitam os estados acima e falhas de inicialização, sem chamada externa ou cobrança.
- [x] O runbook descreve o mecanismo efetivamente implementado e os gates de staging/produção sem tratar teste local como aprovação de release.

## Definition of Done

Implementação, testes dirigidos, revisão de segurança, documentação e [evidência com SHA/ambiente](../../../../../../support/evidence/testing/task-payment-checkout-001-2026-09-27.md) completos; Graphify atualizado após código; nenhuma credencial versionada; blockers de staging/release continuam visíveis. A Task foi validada além do registro do bean: contexto Spring, persistência do provider, recovery e regressões adjacentes. Não houve teste externo ou autorização produtiva.

## Traceability / expected evidence

FR-001; BR-001; UC-001; NFR-001/003/005/006/013; ADR-002/004/007; decisão do owner de 2026-09-24. [Evidência de execução da Phase 16](../../../../../../support/evidence/testing/task-payment-checkout-001-2026-09-27.md): diff, testes dirigidos e adjacentes, reversão sem perda de recovery, documentação operacional e SHA.
